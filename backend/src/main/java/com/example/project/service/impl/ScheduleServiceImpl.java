package com.example.project.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.project.common.BusinessException;
import com.example.project.common.Result;
import com.example.project.common.ResultCode;
import com.example.project.common.constants.Constants;
import com.example.project.common.enums.ActionType;
import com.example.project.common.enums.BusinessType;
import com.example.project.common.enums.EventType;
import com.example.project.common.enums.MeetStatus;
import com.example.project.common.enums.RegistrationStatus;
import com.example.project.common.enums.ScheduleStatus;
import com.example.project.dto.ScheduleGenerateRequest;
import com.example.project.dto.ScheduleGroupAdjustRequest;
import com.example.project.dto.ScheduleMemberAdjust;
import com.example.project.entity.Event;
import com.example.project.entity.EventSlot;
import com.example.project.entity.OperationLog;
import com.example.project.entity.Registration;
import com.example.project.entity.ScheduleGroup;
import com.example.project.entity.ScheduleMember;
import com.example.project.entity.SportsMeet;
import com.example.project.entity.SysUser;
import com.example.project.entity.Venue;
import com.example.project.mapper.EventMapper;
import com.example.project.mapper.EventSlotMapper;
import com.example.project.mapper.OperationLogMapper;
import com.example.project.mapper.RegistrationMapper;
import com.example.project.mapper.ScheduleGroupMapper;
import com.example.project.mapper.ScheduleMemberMapper;
import com.example.project.mapper.SportsMeetMapper;
import com.example.project.mapper.VenueMapper;
import com.example.project.service.ScheduleService;
import com.example.project.service.support.MeetLockTemplate;
import com.example.project.service.support.ScheduleGenerator;
import com.example.project.service.support.ScheduleValidator;
import com.example.project.vo.ScheduleGroupVO;
import com.example.project.vo.ScheduleMemberVO;
import com.example.project.vo.ScheduleVO;
import com.example.project.vo.UnassignedGroupVO;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 赛程编排实现：生成（整体替换草稿）/ 单组调整（先删后插）/ 发布（全量校验 + NOT_REQUIRED）/ 撤销 / POI 导出。
 * 所有编排写操作校验 scheduleVersion，过期返回 409。
 */
@Slf4j
@Service
public class ScheduleServiceImpl implements ScheduleService {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    private final SportsMeetMapper sportsMeetMapper;

    private final EventMapper eventMapper;

    private final EventSlotMapper eventSlotMapper;

    private final VenueMapper venueMapper;

    private final RegistrationMapper registrationMapper;

    private final ScheduleGroupMapper scheduleGroupMapper;

    private final ScheduleMemberMapper scheduleMemberMapper;

    private final OperationLogMapper operationLogMapper;

    private final com.example.project.mapper.SysUserMapper sysUserMapper;

    private final com.example.project.mapper.ResultMapper resultMapper;

    private final MeetLockTemplate meetLockTemplate;

    private final ScheduleValidator scheduleValidator;

    public ScheduleServiceImpl(SportsMeetMapper sportsMeetMapper,
                               EventMapper eventMapper,
                               EventSlotMapper eventSlotMapper,
                               VenueMapper venueMapper,
                               RegistrationMapper registrationMapper,
                               ScheduleGroupMapper scheduleGroupMapper,
                               ScheduleMemberMapper scheduleMemberMapper,
                               OperationLogMapper operationLogMapper,
                               com.example.project.mapper.SysUserMapper sysUserMapper,
                               com.example.project.mapper.ResultMapper resultMapper,
                               MeetLockTemplate meetLockTemplate,
                               ScheduleValidator scheduleValidator) {
        this.sportsMeetMapper = sportsMeetMapper;
        this.eventMapper = eventMapper;
        this.eventSlotMapper = eventSlotMapper;
        this.venueMapper = venueMapper;
        this.registrationMapper = registrationMapper;
        this.scheduleGroupMapper = scheduleGroupMapper;
        this.scheduleMemberMapper = scheduleMemberMapper;
        this.operationLogMapper = operationLogMapper;
        this.sysUserMapper = sysUserMapper;
        this.resultMapper = resultMapper;
        this.meetLockTemplate = meetLockTemplate;
        this.scheduleValidator = scheduleValidator;
    }

    @Override
    public ScheduleVO published(Long meetId, String date, Long venueId, Long eventId) {
        SportsMeet meet = sportsMeetMapper.selectById(meetId);
        if (meet == null || (!com.example.project.common.SecurityUtils.isAdmin()
                && MeetStatus.DRAFT.name().equals(meet.getStatus()))) {
            throw BusinessException.notFound("赛事不存在");
        }
        ScheduleVO vo = buildScheduleVO(meet);
        // 仅展示已发布的正式赛程
        if (!ScheduleStatus.PUBLISHED.name().equals(meet.getScheduleStatus())) {
            vo.getGroups().clear();
            vo.getUnassigned().clear();
            return vo;
        }
        vo.setGroups(filterGroups(vo.getGroups(), date, venueId, eventId));
        return vo;
    }

    @Override
    public ScheduleVO adminSchedule(Long meetId) {
        SportsMeet meet = sportsMeetMapper.selectById(meetId);
        if (meet == null) {
            throw BusinessException.notFound("赛事不存在");
        }
        ScheduleVO vo = buildScheduleVO(meet);
        vo.setGroups(filterGroups(vo.getGroups(), null, null, null));
        return vo;
    }

    @Override
    public ScheduleVO generate(Long meetId, ScheduleGenerateRequest request) {
        Long adminId = com.example.project.common.SecurityUtils.currentUserId();
        ScheduleVO vo = meetLockTemplate.executeWithMeetLock(meetId, meet -> {
            checkVersion(meet, request.getScheduleVersion());
            // 生成前提：CLOSED 且报名截止已到、审核完成（无待初审/待复核记录）
            if (!MeetStatus.CLOSED.name().equals(meet.getStatus())) {
                throw BusinessException.conflict("仅报名关闭（CLOSED）后可生成赛程初稿");
            }
            Long pendingCount = registrationMapper.selectCount(
                    Wrappers.<Registration>lambdaQuery()
                            .inSql(Registration::getEventId,
                                    "SELECT id FROM event WHERE meet_id = " + meetId)
                            .in(Registration::getStatus,
                                    List.of(Constants.REG_STATUS_PENDING_LEADER,
                                            Constants.REG_STATUS_PENDING_ADMIN)));
            if (pendingCount != null && pendingCount > 0) {
                throw BusinessException.conflict("仍有报名未完成两级审核，不能生成赛程");
            }

            // 组装生成输入
            List<Event> events = eventMapper.selectByMeetId(meetId);
            List<ScheduleGenerator.EventPlanInput> inputs = new ArrayList<>();
            for (Event event : events) {
                ScheduleGenerator.EventPlanInput input = new ScheduleGenerator.EventPlanInput();
                input.setEventId(event.getId());
                input.setEventName(event.getName());
                input.setType(event.getType());
                input.setGroupCapacity(event.getGroupCapacity());
                // 仅审核通过报名参与编排，固定排序（学号→报名ID）在生成器内部完成
                List<Registration> approved = registrationMapper.selectList(
                        Wrappers.<Registration>lambdaQuery()
                                .eq(Registration::getEventId, event.getId())
                                .eq(Registration::getStatus, RegistrationStatus.APPROVED.name()));
                Map<Long, SysUser> users = approved.isEmpty() ? Map.of()
                        : sysUserMap(approved.stream().map(Registration::getUserId).toList());
                for (Registration reg : approved) {
                    SysUser user = users.get(reg.getUserId());
                    input.getRegistrations().add(new ScheduleGenerator.RegRef(
                            reg.getId(), reg.getUserId(), user == null ? null : user.getStudentNo()));
                }
                for (EventSlot slot : eventSlotMapper.selectByEventId(event.getId())) {
                    Venue venue = venueMapper.selectById(slot.getVenueId());
                    input.getSlots().add(new ScheduleGenerator.SlotRef(slot.getId(),
                            slot.getVenueId(), venue != null && venue.getEnabled() == 1,
                            slot.getStartTime(), slot.getEndTime(), slot.getSortOrder()));
                }
                inputs.add(input);
            }

            // 纯算法生成计划
            ScheduleGenerator.GenerationPlan plan = ScheduleGenerator.generate(inputs);

            // 事务内整体替换草稿：先删成员再删分组，再按计划重建
            for (Event event : events) {
                List<ScheduleGroup> oldGroups = scheduleGroupMapper.selectList(
                        Wrappers.<ScheduleGroup>lambdaQuery().eq(ScheduleGroup::getEventId, event.getId()));
                for (ScheduleGroup oldGroup : oldGroups) {
                    scheduleMemberMapper.deleteByGroupId(oldGroup.getId());
                }
                scheduleGroupMapper.deleteByEventId(event.getId());
            }
            Map<Long, String> eventNames = new HashMap<>();
            for (ScheduleGenerator.PlannedGroup planned : plan.getGroups()) {
                ScheduleGroup group = new ScheduleGroup();
                group.setEventId(planned.getEventId());
                group.setGroupNo(planned.getGroupNo());
                group.setSlotId(planned.getSlotId());
                group.setUnassignedReason(planned.getUnassignedReason());
                scheduleGroupMapper.insert(group);
                for (ScheduleGenerator.PlannedMember member : planned.getMembers()) {
                    ScheduleMember scheduleMember = new ScheduleMember();
                    scheduleMember.setGroupId(group.getId());
                    scheduleMember.setRegistrationId(member.getRegistrationId());
                    scheduleMember.setPositionNo(member.getPositionNo());
                    scheduleMemberMapper.insert(scheduleMember);
                }
            }
            for (Event event : events) {
                eventNames.put(event.getId(), event.getName());
            }

            // 版本 +1，状态置草稿
            SportsMeet update = new SportsMeet();
            update.setId(meetId);
            update.setScheduleStatus(ScheduleStatus.DRAFT.name());
            update.setScheduleVersion(meet.getScheduleVersion() + 1);
            sportsMeetMapper.updateById(update);
            writeLog(meetId, meetId, ActionType.GENERATE, adminId, null, null,
                    String.format("{\"scheduleVersion\":%d,\"groupCount\":%d}",
                            meet.getScheduleVersion() + 1, plan.groupCount()));

            // 回显：未安排信息
            List<UnassignedGroupVO> unassigned = new ArrayList<>();
            for (ScheduleGenerator.PlannedGroup planned : plan.getGroups()) {
                if (planned.getSlotId() == null) {
                    unassigned.add(new UnassignedGroupVO(planned.getEventId(),
                            eventNames.get(planned.getEventId()), planned.getGroupNo(),
                            planned.getUnassignedReason()));
                }
            }
            ScheduleVO result = new ScheduleVO();
            result.setMeetId(meetId);
            result.setMeetName(meet.getName());
            result.setScheduleStatus(ScheduleStatus.DRAFT.name());
            result.setScheduleVersion(meet.getScheduleVersion() + 1);
            result.setGroupCount(plan.groupCount());
            result.setAssignedCount((int) plan.assignedCount());
            result.setUnassigned(unassigned);
            return result;
        });
        return buildScheduleVO(sportsMeetMapper.selectById(meetId));
    }

    @Override
    public void adjustGroup(Long groupId, ScheduleGroupAdjustRequest request) {
        Long adminId = com.example.project.common.SecurityUtils.currentUserId();
        ScheduleGroup group = scheduleGroupMapper.selectById(groupId);
        if (group == null) {
            throw BusinessException.notFound("分组不存在");
        }
        Event event = eventMapper.selectById(group.getEventId());
        if (event == null) {
            throw BusinessException.notFound("项目不存在");
        }
        meetLockTemplate.executeWithMeetLock(event.getMeetId(), meet -> {
            checkVersion(meet, request.getScheduleVersion());
            if (!ScheduleStatus.DRAFT.name().equals(meet.getScheduleStatus())) {
                throw BusinessException.conflict("仅草稿赛程可调整");
            }
            ScheduleGroup lockedGroup = scheduleGroupMapper.selectById(groupId);
            List<ScheduleMember> existingMembers = scheduleMemberMapper.selectByGroupId(groupId);
            Set<Long> existingIds = existingMembers.stream()
                    .map(ScheduleMember::getRegistrationId).collect(java.util.stream.Collectors.toSet());

            // 成员集合必须完全一致（不跨组、不新增、不删除）
            Set<Long> requestIds = request.getMembers().stream()
                    .map(ScheduleMemberAdjust::getRegistrationId)
                    .collect(java.util.stream.Collectors.toSet());
            if (!existingIds.equals(requestIds)) {
                throw BusinessException.badRequest("成员集合与原组不一致，仅允许调整顺序与时段");
            }
            // 位置号组内唯一且从 1 开始（先删后插避开唯一键，此处校验请求数据）
            Set<Integer> positions = new HashSet<>();
            for (ScheduleMemberAdjust member : request.getMembers()) {
                if (!positions.add(member.getPositionNo())) {
                    throw BusinessException.badRequest("位置号重复：" + member.getPositionNo());
                }
            }

            // 校验新时段：属同一项目、场地启用、类型匹配、场地不冲突、运动员不冲突
            if (request.getSlotId() != null) {
                validateSlotForGroup(event, request.getSlotId(), groupId);
            }

            // 事务内先删后插，避免逐行交换触发 (group_id, position_no) 唯一键
            scheduleMemberMapper.deleteByGroupId(groupId);
            Map<Long, Integer> positionMap = new HashMap<>();
            for (ScheduleMemberAdjust member : request.getMembers()) {
                positionMap.put(member.getRegistrationId(), member.getPositionNo());
            }
            for (Long registrationId : existingIds) {
                ScheduleMember member = new ScheduleMember();
                member.setGroupId(groupId);
                member.setRegistrationId(registrationId);
                member.setPositionNo(positionMap.get(registrationId));
                scheduleMemberMapper.insert(member);
            }
            // 仅在提供 slotId 时更新时段（含置空保留未安排语义）
            ScheduleGroup groupUpdate = new ScheduleGroup();
            groupUpdate.setId(groupId);
            groupUpdate.setSlotId(request.getSlotId());
            groupUpdate.setUnassignedReason(request.getSlotId() == null ? "管理员手动置为未安排" : null);
            scheduleGroupMapper.updateById(groupUpdate);

            SportsMeet update = new SportsMeet();
            update.setId(meet.getId());
            update.setScheduleVersion(meet.getScheduleVersion() + 1);
            sportsMeetMapper.updateById(update);
            writeLog(meet.getId(), event.getId(), ActionType.UPDATE, adminId, null, null,
                    String.format("{\"groupId\":%d,\"slotId\":%s,\"scheduleVersion\":%d}",
                            groupId, request.getSlotId(), meet.getScheduleVersion() + 1));
            return null;
        });
    }

    @Override
    public ScheduleVO publish(Long meetId, ScheduleGenerateRequest request) {
        Long adminId = com.example.project.common.SecurityUtils.currentUserId();
        return meetLockTemplate.executeWithMeetLock(meetId, meet -> {
            checkVersion(meet, request.getScheduleVersion());
            if (!MeetStatus.CLOSED.name().equals(meet.getStatus())) {
                throw BusinessException.conflict("仅报名关闭（CLOSED）后可发布赛程");
            }
            // 发布前提：须先生成草稿初稿，且不可重复发布
            if (ScheduleStatus.NONE.name().equals(meet.getScheduleStatus())) {
                throw BusinessException.conflict("请先生成赛程初稿");
            }
            if (!ScheduleStatus.DRAFT.name().equals(meet.getScheduleStatus())) {
                throw BusinessException.conflict("赛程已发布，不可重复发布");
            }
            // 发布前全量校验：覆盖一致 / 无未安排 / 无场地冲突 / 无运动员冲突
            scheduleValidator.validatePublish(meetId);

            SportsMeet update = new SportsMeet();
            update.setId(meetId);
            update.setScheduleStatus(ScheduleStatus.PUBLISHED.name());
            update.setScheduleVersion(meet.getScheduleVersion() + 1);
            sportsMeetMapper.updateById(update);

            // 无审核通过报名的项目 result_status=NOT_REQUIRED（同事务）
            List<Event> events = eventMapper.selectByMeetId(meetId);
            for (Event event : events) {
                Long approvedCount = registrationMapper.selectCount(
                        Wrappers.<Registration>lambdaQuery()
                                .eq(Registration::getEventId, event.getId())
                                .eq(Registration::getStatus, RegistrationStatus.APPROVED.name()));
                if (approvedCount == null || approvedCount == 0) {
                    Event eventUpdate = new Event();
                    eventUpdate.setId(event.getId());
                    eventUpdate.setResultStatus("NOT_REQUIRED");
                    eventMapper.updateById(eventUpdate);
                }
            }
            writeLog(meetId, meetId, ActionType.PUBLISH, adminId, null, null,
                    String.format("{\"scheduleVersion\":%d}", meet.getScheduleVersion() + 1));
            return buildScheduleVO(sportsMeetMapper.selectById(meetId));
        });
    }

    @Override
    public void unpublish(Long meetId, ScheduleGenerateRequest request) {
        Long adminId = com.example.project.common.SecurityUtils.currentUserId();
        meetLockTemplate.executeWithMeetLock(meetId, meet -> {
            checkVersion(meet, request.getScheduleVersion());
            // 撤销前提：赛事须处于报名结束（CLOSED）状态
            if (!MeetStatus.CLOSED.name().equals(meet.getStatus())) {
                throw BusinessException.conflict("仅报名关闭（CLOSED）后可撤销赛程发布");
            }
            if (!ScheduleStatus.PUBLISHED.name().equals(meet.getScheduleStatus())) {
                throw BusinessException.conflict("当前赛程未发布，无需撤销");
            }
            // 撤销前提：全届无任何成绩记录
            Long resultCount = countMeetResults(meetId);
            if (resultCount != null && resultCount > 0) {
                throw BusinessException.conflict("本届已存在成绩记录，不可撤销赛程发布");
            }
            SportsMeet update = new SportsMeet();
            update.setId(meetId);
            update.setScheduleStatus(ScheduleStatus.DRAFT.name());
            update.setScheduleVersion(meet.getScheduleVersion() + 1);
            sportsMeetMapper.updateById(update);
            // 无参赛项目恢复 DRAFT
            List<Event> events = eventMapper.selectByMeetId(meetId);
            for (Event event : events) {
                if ("NOT_REQUIRED".equals(event.getResultStatus())) {
                    Event eventUpdate = new Event();
                    eventUpdate.setId(event.getId());
                    eventUpdate.setResultStatus("DRAFT");
                    eventMapper.updateById(eventUpdate);
                }
            }
            writeLog(meetId, meetId, ActionType.UNPUBLISH, adminId, null,
                    String.format("{\"scheduleVersion\":%d}", meet.getScheduleVersion()),
                    String.format("{\"scheduleVersion\":%d}", meet.getScheduleVersion() + 1));
            return null;
        });
    }

    @Override
    public void exportXlsx(Long meetId, HttpServletResponse response) {
        SportsMeet meet = sportsMeetMapper.selectById(meetId);
        if (meet == null) {
            writeJsonError(response, HttpServletResponse.SC_NOT_FOUND, "赛事不存在");
            return;
        }
        if (!ScheduleStatus.PUBLISHED.name().equals(meet.getScheduleStatus())) {
            writeJsonError(response, HttpServletResponse.SC_CONFLICT, "赛程尚未发布，无法导出秩序册");
            return;
        }
        // 重新查库生成正式数据
        List<ScheduleGroupVO> groups = scheduleGroupMapper.selectGroupVOsByMeet(meetId);
        List<ScheduleMemberVO> members = scheduleGroupMapper.selectMemberVOsByMeet(meetId);
        Map<Long, List<ScheduleMemberVO>> membersByGroup = new HashMap<>();
        for (ScheduleMemberVO member : members) {
            membersByGroup.computeIfAbsent(member.getGroupId(), k -> new ArrayList<>()).add(member);
        }
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("秩序册");
            CellStyle headerStyle = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            headerStyle.setFont(font);
            String[] headers = {"项目", "组次", "道次/顺序", "参赛号", "姓名", "院系", "场地", "时间"};
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }
            int rowIndex = 1;
            for (ScheduleGroupVO group : groups) {
                String time = group.getStartTime() == null ? "未安排"
                        : group.getStartTime().format(TIME_FORMAT) + "-"
                        + group.getEndTime().format(TIME_FORMAT);
                List<ScheduleMemberVO> groupMembers =
                        membersByGroup.getOrDefault(group.getId(), List.of());
                if (groupMembers.isEmpty()) {
                    Row row = sheet.createRow(rowIndex++);
                    row.createCell(0).setCellValue(group.getEventName());
                    row.createCell(1).setCellValue(group.getGroupNo());
                    row.createCell(6).setCellValue(group.getVenueName() == null ? "未安排" : group.getVenueName());
                    row.createCell(7).setCellValue(time);
                    row.createCell(3).setCellValue("未安排原因：" + (group.getUnassignedReason() == null
                            ? "未知" : group.getUnassignedReason()));
                } else {
                    for (ScheduleMemberVO member : groupMembers) {
                        Row row = sheet.createRow(rowIndex++);
                        row.createCell(0).setCellValue(group.getEventName());
                        row.createCell(1).setCellValue(group.getGroupNo());
                        row.createCell(2).setCellValue(member.getPositionNo());
                        row.createCell(3).setCellValue(member.getParticipantNo());
                        row.createCell(4).setCellValue(member.getRealName());
                        row.createCell(5).setCellValue(member.getDepartmentName() == null
                                ? "—" : member.getDepartmentName());
                        row.createCell(6).setCellValue(group.getVenueName() == null
                                ? "未安排" : group.getVenueName());
                        row.createCell(7).setCellValue(time);
                    }
                }
            }
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }
            String fileName = URLEncoder.encode(meet.getName() + "秩序册.xlsx", StandardCharsets.UTF_8);
            response.setContentType(
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + fileName);
            workbook.write(response.getOutputStream());
            response.getOutputStream().flush();
        } catch (IOException e) {
            log.error("秩序册导出失败: meetId={}", meetId, e);
            writeJsonError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "导出失败，请重试");
        }
    }

    // ---------- 私有辅助 ----------

    /** 版本一致性校验：携带版本与当前版本不一致 → 409 提示刷新 */
    private void checkVersion(SportsMeet meet, Integer requestVersion) {
        if (requestVersion == null || !requestVersion.equals(meet.getScheduleVersion())) {
            throw BusinessException.conflict(
                    String.format("赛程版本已过期（当前 v%d，请求 v%d），请刷新后重试",
                            meet.getScheduleVersion(), requestVersion));
        }
    }

    private Map<Long, SysUser> sysUserMap(List<Long> userIds) {
        Map<Long, SysUser> map = new HashMap<>();
        List<SysUser> users = userIds.isEmpty() ? List.of() : sysUserMapper.selectBatchIds(userIds);
        for (SysUser user : users) {
            map.put(user.getId(), user);
        }
        return map;
    }

    private ScheduleVO buildScheduleVO(SportsMeet meet) {
        ScheduleVO vo = new ScheduleVO();
        vo.setMeetId(meet.getId());
        vo.setMeetName(meet.getName());
        vo.setScheduleStatus(meet.getScheduleStatus());
        vo.setScheduleVersion(meet.getScheduleVersion());
        List<ScheduleGroupVO> groups = scheduleGroupMapper.selectGroupVOsByMeet(meet.getId());
        Map<Long, List<ScheduleMemberVO>> membersByGroup = new HashMap<>();
        for (ScheduleMemberVO member : scheduleGroupMapper.selectMemberVOsByMeet(meet.getId())) {
            membersByGroup.computeIfAbsent(member.getGroupId(), k -> new ArrayList<>()).add(member);
        }
        for (ScheduleGroupVO group : groups) {
            group.setMembers(membersByGroup.getOrDefault(group.getId(), List.of()));
            if (group.getSlotId() == null) {
                vo.getUnassigned().add(new UnassignedGroupVO(group.getEventId(), group.getEventName(),
                        group.getGroupNo(), group.getUnassignedReason()));
            }
        }
        vo.setGroups(groups);
        vo.setGroupCount(groups.size());
        vo.setAssignedCount((int) groups.stream().filter(g -> g.getSlotId() != null).count());
        return vo;
    }

    /** 通用赛程筛选：日期 / 场地 / 项目 */
    private List<ScheduleGroupVO> filterGroups(List<ScheduleGroupVO> groups, String date,
                                               Long venueId, Long eventId) {
        List<ScheduleGroupVO> filtered = new ArrayList<>();
        for (ScheduleGroupVO group : groups) {
            if (date != null && !date.isBlank() && group.getStartTime() != null
                    && !group.getStartTime().toLocalDate().toString().equals(date)) {
                continue;
            }
            if (venueId != null && !venueId.equals(group.getVenueId())) {
                continue;
            }
            if (eventId != null && !eventId.equals(group.getEventId())) {
                continue;
            }
            filtered.add(group);
        }
        return filtered;
    }

    /** 单组调整时段校验：属同一项目、场地启用、类型匹配、场地时间不冲突、运动员时段不冲突 */
    private void validateSlotForGroup(Event event, Long slotId, Long groupId) {
        EventSlot slot = eventSlotMapper.selectById(slotId);
        if (slot == null || !slot.getEventId().equals(event.getId())) {
            throw BusinessException.badRequest("候选时段不属于该项目");
        }
        Venue venue = venueMapper.selectById(slot.getVenueId());
        if (venue == null || venue.getEnabled() == null || venue.getEnabled() != 1) {
            throw BusinessException.badRequest("场地已停用，不可选用");
        }
        if (EventType.TRACK.name().equals(event.getType())
                && (venue.getLaneCount() == null || venue.getLaneCount() < event.getGroupCapacity())) {
            throw BusinessException.badRequest("场地道数不足");
        }
        // 场地冲突：其他组占用同一场地且时间相交
        List<ScheduleGroupVO> allGroups = scheduleGroupMapper.selectGroupVOsByMeet(event.getMeetId());
        Map<Long, ScheduleGroupVO> groupById = new HashMap<>();
        for (ScheduleGroupVO g : allGroups) {
            groupById.put(g.getId(), g);
        }
        for (ScheduleGroupVO other : allGroups) {
            if (other.getId().equals(groupId) || other.getSlotId() == null) {
                continue;
            }
            if (slot.getVenueId().equals(other.getVenueId())
                    && slot.getStartTime().isBefore(other.getEndTime())
                    && other.getStartTime().isBefore(slot.getEndTime())) {
                throw BusinessException.conflict(String.format("与%s第%d组的场地时段冲突",
                        other.getEventName(), other.getGroupNo()));
            }
        }
        // 运动员冲突：该组参赛者在本届其他组的时段与本候选块相交
        List<ScheduleMember> groupMembers = scheduleMemberMapper.selectByGroupId(groupId);
        if (groupMembers.isEmpty()) {
            return;
        }
        List<Registration> regs = registrationMapper.selectBatchIds(
                groupMembers.stream().map(ScheduleMember::getRegistrationId).toList());
        Map<Long, Long> regToUser = new HashMap<>();
        for (Registration reg : regs) {
            regToUser.put(reg.getId(), reg.getUserId());
        }
        for (ScheduleGroupVO other : allGroups) {
            if (other.getId().equals(groupId) || other.getSlotId() == null
                    || other.getStartTime() == null) {
                continue;
            }
            for (ScheduleMemberVO member : other.getMembers()) {
                Long userId = regToUser.get(member.getRegistrationId());
                if (userId != null && slot.getStartTime().isBefore(other.getEndTime())
                        && other.getStartTime().isBefore(slot.getEndTime())) {
                    throw BusinessException.conflict("该时段与组内运动员其他比赛时段冲突");
                }
            }
        }
    }

    private Long countMeetResults(Long meetId) {
        return resultMapper.selectCount(
                Wrappers.<com.example.project.entity.ResultEntity>lambdaQuery()
                        .inSql(com.example.project.entity.ResultEntity::getRegistrationId,
                                "SELECT id FROM registration WHERE event_id IN "
                                        + "(SELECT id FROM event WHERE meet_id = " + meetId + ")"));
    }

    private void writeLog(Long meetId, Long businessId, ActionType action, Long operatorId,
                          String reason, String beforeData, String afterData) {
        OperationLog log1 = new OperationLog();
        log1.setMeetId(meetId);
        log1.setBusinessType(BusinessType.SCHEDULE.name());
        log1.setBusinessId(businessId);
        log1.setAction(action.name());
        log1.setOperatorId(operatorId);
        log1.setReason(reason);
        log1.setBeforeData(beforeData);
        log1.setAfterData(afterData);
        operationLogMapper.insert(log1);
    }

    private void writeJsonError(HttpServletResponse response, int status, String message) {
        try {
            response.setStatus(status);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write(new com.fasterxml.jackson.databind.ObjectMapper()
                    .writeValueAsString(Result.fail(status, message)));
        } catch (IOException e) {
            log.error("写导出错误响应失败", e);
        }
    }
}
