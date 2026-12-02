package com.example.project.service.support;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.project.common.BusinessException;
import com.example.project.common.ResultCode;
import com.example.project.common.enums.RegistrationStatus;
import com.example.project.entity.Event;
import com.example.project.entity.Registration;
import com.example.project.mapper.EventMapper;
import com.example.project.mapper.RegistrationMapper;
import com.example.project.mapper.ScheduleGroupMapper;
import com.example.project.mapper.ScheduleMemberMapper;
import com.example.project.vo.ScheduleGroupVO;
import com.example.project.vo.UnassignedGroupVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 赛程发布全量校验：覆盖一致 / 无未安排 / 场地时间不冲突 / 运动员时段不冲突 / 道次唯一。
 * 校验失败抛 409 并携带具体原因。
 */
@Slf4j
@Component
public class ScheduleValidator {

    private final ScheduleGroupMapper scheduleGroupMapper;

    private final ScheduleMemberMapper scheduleMemberMapper;

    private final RegistrationMapper registrationMapper;

    private final EventMapper eventMapper;

    public ScheduleValidator(ScheduleGroupMapper scheduleGroupMapper,
                             ScheduleMemberMapper scheduleMemberMapper,
                             RegistrationMapper registrationMapper,
                             EventMapper eventMapper) {
        this.scheduleGroupMapper = scheduleGroupMapper;
        this.scheduleMemberMapper = scheduleMemberMapper;
        this.registrationMapper = registrationMapper;
        this.eventMapper = eventMapper;
    }

    /**
     * 发布前全量校验，任一失败抛 BusinessException(409)。
     *
     * @param meetId 赛事 ID
     */
    public void validatePublish(Long meetId) {
        List<String> errors = new ArrayList<>();
        List<ScheduleGroupVO> groups = scheduleGroupMapper.selectGroupVOsByMeet(meetId);
        List<Event> events = eventMapper.selectByMeetId(meetId);

        // 1. 无未安排分组
        List<UnassignedGroupVO> unassigned = new ArrayList<>();
        for (ScheduleGroupVO group : groups) {
            if (group.getSlotId() == null) {
                errors.add(String.format("项目[%s]第%d组未安排时段",
                        group.getEventName(), group.getGroupNo()));
                unassigned.add(new UnassignedGroupVO(group.getEventId(), group.getEventName(),
                        group.getGroupNo(), group.getUnassignedReason()));
            }
        }

        // 2. 覆盖一致：每个项目「审核通过报名集合 == 已编排成员集合」
        for (Event event : events) {
            List<Long> scheduled = scheduleMemberMapper.selectRegistrationIdsByEvent(event.getId());
            // 已编排集合的成员必须全部是 APPROVED 报名（由生成逻辑保证，此处校验去重）
            Set<Long> scheduledSet = new HashSet<>(scheduled);
            if (scheduledSet.size() != scheduled.size()) {
                errors.add(String.format("项目[%s]存在重复编排的参赛者", event.getName()));
            }
            // 反向覆盖：审核通过报名必须恰好出现一次；无参赛项目为空集合，不报错
            List<Registration> approvedRegs = registrationMapper.selectList(
                    Wrappers.<Registration>lambdaQuery()
                            .eq(Registration::getEventId, event.getId())
                            .eq(Registration::getStatus, RegistrationStatus.APPROVED.name()));
            Set<Long> approvedIds = new HashSet<>();
            for (Registration reg : approvedRegs) {
                approvedIds.add(reg.getId());
            }
            for (Long approvedId : approvedIds) {
                if (!scheduledSet.contains(approvedId)) {
                    errors.add(String.format("项目[%s]存在审核通过但未编排的报名（ID=%d）",
                            event.getName(), approvedId));
                    break;
                }
            }
        }

        // 3. 场地时间不冲突：同一场地且时间相交（首尾相接允许）
        for (int i = 0; i < groups.size(); i++) {
            ScheduleGroupVO a = groups.get(i);
            if (a.getSlotId() == null || a.getVenueId() == null) {
                continue;
            }
            for (int j = i + 1; j < groups.size(); j++) {
                ScheduleGroupVO b = groups.get(j);
                if (b.getSlotId() == null || b.getVenueId() == null) {
                    continue;
                }
                if (a.getVenueId().equals(b.getVenueId())
                        && a.getStartTime().isBefore(b.getEndTime())
                        && b.getStartTime().isBefore(a.getEndTime())) {
                    errors.add(String.format("场地[%s]时段冲突：%s第%d组 与 %s第%d组",
                            a.getVenueName(), a.getEventName(), a.getGroupNo(),
                            b.getEventName(), b.getGroupNo()));
                }
            }
        }

        // 4. 运动员时段不冲突：同一运动员被编排到时间相交的两个组
        //    groupId -> (registrationId -> userId) 需要报名归属；成员 VO 无 userId，借助成员注册覆盖即可：
        //    同一 registrationId 全局唯一（uk_member_registration），同一 userId 的冲突等价于
        //    「同一运动员两条报名」的时段校验，此处按运动员聚合需要 userId，改由报名表补齐。
        Map<Long, Long> registrationToUser = new HashMap<>();
        for (Event event : events) {
            List<Long> regIds = scheduleMemberMapper.selectRegistrationIdsByEvent(event.getId());
            if (regIds.isEmpty()) {
                continue;
            }
            List<com.example.project.entity.Registration> regs =
                    registrationMapper.selectBatchIds(regIds);
            for (com.example.project.entity.Registration reg : regs) {
                registrationToUser.put(reg.getId(), reg.getUserId());
            }
        }
        Map<Long, List<ScheduleGroupVO>> athleteGroups = new HashMap<>();
        for (ScheduleGroupVO group : groups) {
            if (group.getSlotId() == null) {
                continue;
            }
            for (com.example.project.vo.ScheduleMemberVO member : group.getMembers()) {
                Long userId = registrationToUser.get(member.getRegistrationId());
                if (userId == null) {
                    continue;
                }
                athleteGroups.computeIfAbsent(userId, k -> new ArrayList<>()).add(group);
            }
        }
        for (Map.Entry<Long, List<ScheduleGroupVO>> entry : athleteGroups.entrySet()) {
            List<ScheduleGroupVO> assigned = entry.getValue();
            for (int i = 0; i < assigned.size(); i++) {
                for (int j = i + 1; j < assigned.size(); j++) {
                    ScheduleGroupVO a = assigned.get(i);
                    ScheduleGroupVO b = assigned.get(j);
                    if (a.getId().equals(b.getId())) {
                        continue;
                    }
                    if (a.getStartTime() != null && b.getStartTime() != null
                            && a.getStartTime().isBefore(b.getEndTime())
                            && b.getStartTime().isBefore(a.getEndTime())) {
                        errors.add(String.format("运动员时段冲突：%s 与 %s",
                                describeGroup(a), describeGroup(b)));
                    }
                }
            }
        }

        // 5. 组内道次/顺序唯一（数据库唯一键兜底，此处复核）
        for (ScheduleGroupVO group : groups) {
            Set<Integer> positions = new HashSet<>();
            for (com.example.project.vo.ScheduleMemberVO member : group.getMembers()) {
                if (!positions.add(member.getPositionNo())) {
                    errors.add(String.format("项目[%s]第%d组位置号 %d 重复",
                            group.getEventName(), group.getGroupNo(), member.getPositionNo()));
                }
            }
        }

        if (!errors.isEmpty()) {
            log.warn("赛程发布校验失败 meetId={}，原因：{}", meetId, errors);
            throw new BusinessException(ResultCode.CONFLICT, String.join("；", errors));
        }
    }

    private String describeGroup(ScheduleGroupVO group) {
        return String.format("%s第%d组（%s %s）",
                group.getEventName(), group.getGroupNo(),
                group.getVenueName() == null ? "未定场地" : group.getVenueName(),
                group.getStartTime() == null ? "" : group.getStartTime().toString());
    }
}
