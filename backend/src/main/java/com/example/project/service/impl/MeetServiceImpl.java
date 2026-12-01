package com.example.project.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.project.common.BusinessException;
import com.example.project.common.ResultCode;
import com.example.project.common.enums.EventResultStatus;
import com.example.project.common.enums.MeetStatus;
import com.example.project.common.enums.ScheduleStatus;
import com.example.project.dto.MeetCreateRequest;
import com.example.project.dto.MeetTransitionRequest;
import com.example.project.dto.MeetUpdateRequest;
import com.example.project.entity.Event;
import com.example.project.entity.Registration;
import com.example.project.entity.ResultEntity;
import com.example.project.entity.SportsMeet;
import com.example.project.mapper.EventMapper;
import com.example.project.mapper.RegistrationMapper;
import com.example.project.mapper.ResultMapper;
import com.example.project.mapper.SportsMeetMapper;
import com.example.project.service.MeetService;
import com.example.project.vo.MeetVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 赛事服务实现：可见性过滤、可编辑规则锁定、状态机流转。
 */
@Slf4j
@Service
public class MeetServiceImpl implements MeetService {

    private final SportsMeetMapper sportsMeetMapper;

    private final EventMapper eventMapper;

    private final RegistrationMapper registrationMapper;

    private final ResultMapper resultMapper;

    private final ObjectMapper objectMapper;

    public MeetServiceImpl(SportsMeetMapper sportsMeetMapper,
                           EventMapper eventMapper,
                           RegistrationMapper registrationMapper,
                           ResultMapper resultMapper,
                           ObjectMapper objectMapper) {
        this.sportsMeetMapper = sportsMeetMapper;
        this.eventMapper = eventMapper;
        this.registrationMapper = registrationMapper;
        this.resultMapper = resultMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<MeetVO> list() {
        boolean admin = com.example.project.common.SecurityUtils.isAdmin();
        List<SportsMeet> meets = sportsMeetMapper.selectList(
                Wrappers.<SportsMeet>lambdaQuery().orderByDesc(SportsMeet::getId));
        return meets.stream()
                .filter(meet -> admin || !MeetStatus.DRAFT.name().equals(meet.getStatus()))
                .map(this::toVO)
                .collect(Collectors.toList());
    }

    @Override
    public MeetVO get(Long id) {
        SportsMeet meet = sportsMeetMapper.selectById(id);
        if (meet == null || (!com.example.project.common.SecurityUtils.isAdmin()
                && MeetStatus.DRAFT.name().equals(meet.getStatus()))) {
            // 非管理员查询草稿统一隐藏
            throw BusinessException.notFound("赛事不存在");
        }
        return toVO(meet);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MeetVO create(MeetCreateRequest request) {
        validateTimes(request.getRegistrationStart(), request.getRegistrationEnd(),
                request.getCompetitionStart(), request.getCompetitionEnd());
        validatePointsRule(request.getPointsRule());

        SportsMeet meet = new SportsMeet();
        meet.setName(request.getName().trim());
        meet.setRegistrationStart(request.getRegistrationStart());
        meet.setRegistrationEnd(request.getRegistrationEnd());
        meet.setCompetitionStart(request.getCompetitionStart());
        meet.setCompetitionEnd(request.getCompetitionEnd());
        meet.setMaxEventsPerAthlete(request.getMaxEventsPerAthlete());
        meet.setPointsRule(request.getPointsRule().trim());
        meet.setStatus(MeetStatus.DRAFT.name());
        meet.setScheduleStatus(ScheduleStatus.NONE.name());
        meet.setScheduleVersion(0);
        sportsMeetMapper.insert(meet);
        return toVO(meet);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MeetVO update(Long id, MeetUpdateRequest request) {
        // 编辑走赛事行锁，与报名/编排等操作互斥
        SportsMeet meet = sportsMeetMapper.selectForUpdate(id);
        if (meet == null) {
            throw BusinessException.notFound("赛事不存在");
        }
        boolean registrationOpened = !MeetStatus.DRAFT.name().equals(meet.getStatus());

        if (registrationOpened) {
            // 开放报名后锁定兼项上限与积分方案
            if (request.getMaxEventsPerAthlete() != null
                    && !request.getMaxEventsPerAthlete().equals(meet.getMaxEventsPerAthlete())) {
                throw BusinessException.conflict("报名已开放，兼项上限不可修改");
            }
            if (request.getPointsRule() != null
                    && !request.getPointsRule().trim().equals(meet.getPointsRule())) {
                throw BusinessException.conflict("报名已开放，积分方案不可修改");
            }
        }

        LocalDateTime regStart = request.getRegistrationStart() != null
                ? request.getRegistrationStart() : meet.getRegistrationStart();
        LocalDateTime regEnd = request.getRegistrationEnd() != null
                ? request.getRegistrationEnd() : meet.getRegistrationEnd();
        java.time.LocalDate compStart = request.getCompetitionStart() != null
                ? request.getCompetitionStart() : meet.getCompetitionStart();
        java.time.LocalDate compEnd = request.getCompetitionEnd() != null
                ? request.getCompetitionEnd() : meet.getCompetitionEnd();
        validateTimes(regStart, regEnd, compStart, compEnd);
        if (request.getPointsRule() != null) {
            validatePointsRule(request.getPointsRule());
        }

        SportsMeet update = new SportsMeet();
        update.setId(id);
        update.setName(request.getName() != null ? request.getName().trim() : null);
        update.setRegistrationStart(request.getRegistrationStart());
        update.setRegistrationEnd(request.getRegistrationEnd());
        update.setCompetitionStart(request.getCompetitionStart());
        update.setCompetitionEnd(request.getCompetitionEnd());
        update.setMaxEventsPerAthlete(registrationOpened ? null : request.getMaxEventsPerAthlete());
        update.setPointsRule(registrationOpened ? null
                : (request.getPointsRule() != null ? request.getPointsRule().trim() : null));
        sportsMeetMapper.updateById(update);
        return toVO(sportsMeetMapper.selectById(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void transition(Long id, MeetTransitionRequest request) {
        SportsMeet meet = sportsMeetMapper.selectForUpdate(id);
        if (meet == null) {
            throw BusinessException.notFound("赛事不存在");
        }
        String current = meet.getStatus();
        String target = request.getTargetStatus();

        // 相邻状态白名单 + 无成绩时 RUNNING→CLOSED
        boolean allowed = false;
        switch (current) {
            case "DRAFT" -> allowed = "REGISTRATION".equals(target);
            case "REGISTRATION" -> allowed = "CLOSED".equals(target);
            case "CLOSED" -> allowed = "RUNNING".equals(target);
            case "RUNNING" -> allowed = "FINISHED".equals(target) || "CLOSED".equals(target);
            default -> allowed = false;
        }
        if (!allowed) {
            throw BusinessException.conflict(String.format("不允许从 %s 流转到 %s", current, target));
        }

        switch (target) {
            case "REGISTRATION", "RUNNING" -> {
                if ("RUNNING".equals(target)
                        && !ScheduleStatus.PUBLISHED.name().equals(meet.getScheduleStatus())) {
                    throw BusinessException.conflict("进入比赛状态前必须已发布正式赛程");
                }
                // 激活冲突：单活动赛事由 active_flag 唯一索引兜底，这里先显式检查给出友好提示
                Long activeCount = sportsMeetMapper.selectCount(Wrappers.<SportsMeet>lambdaQuery()
                        .ne(SportsMeet::getId, id)
                        .in(SportsMeet::getStatus,
                                List.of("REGISTRATION", "CLOSED", "RUNNING")));
                if (activeCount != null && activeCount > 0) {
                    throw BusinessException.conflict("已存在进行中的赛事，同一时间仅允许一届活动赛事");
                }
            }
            case "CLOSED" -> {
                // REGISTRATION→CLOSED 须已到报名截止时间
                if ("REGISTRATION".equals(current)
                        && LocalDateTime.now().isBefore(meet.getRegistrationEnd())) {
                    throw BusinessException.conflict("未到报名截止时间，不能关闭报名");
                }
                // RUNNING→CLOSED 仅允许全届无任何成绩记录
                if ("RUNNING".equals(current)) {
                    Long resultCount = resultMapper.selectCount(
                            Wrappers.<ResultEntity>lambdaQuery()
                                    .inSql(ResultEntity::getRegistrationId,
                                            "SELECT id FROM registration WHERE event_id IN "
                                                    + "(SELECT id FROM event WHERE meet_id = " + id + ")"));
                    if (resultCount != null && resultCount > 0) {
                        throw BusinessException.conflict("本届已存在成绩记录，不能回退到报名关闭状态");
                    }
                }
            }
            case "FINISHED" -> {
                // 有参赛者的项目必须 PUBLISHED，无参赛者的项目必须 NOT_REQUIRED
                List<Event> events = eventMapper.selectByMeetId(id);
                for (Event event : events) {
                    boolean hasParticipants = registrationMapper.selectCount(
                            Wrappers.<Registration>lambdaQuery()
                                    .eq(Registration::getEventId, event.getId())
                                    .eq(Registration::getStatus, "APPROVED")) > 0;
                    if (hasParticipants
                            && !EventResultStatus.PUBLISHED.name().equals(event.getResultStatus())) {
                        throw BusinessException.conflict(
                                String.format("项目[%s]成绩尚未发布，不能结束赛事", event.getName()));
                    }
                    if (!hasParticipants
                            && !EventResultStatus.NOT_REQUIRED.name().equals(event.getResultStatus())) {
                        throw BusinessException.conflict(
                                String.format("项目[%s]无参赛者，须先发布赛程置为无需成绩", event.getName()));
                    }
                }
            }
            default -> {
                // 不可能到达（上方白名单已拦截）
            }
        }

        SportsMeet update = new SportsMeet();
        update.setId(id);
        update.setStatus(target);
        try {
            sportsMeetMapper.updateById(update);
        } catch (org.springframework.dao.DuplicateKeyException e) {
            // active_flag 唯一索引兜底：并发激活也只有一届
            throw BusinessException.conflict("已存在进行中的赛事，同一时间仅允许一届活动赛事");
        }
        log.info("赛事状态流转: meetId={} {} -> {}", id, current, target);
    }

    // ---------- 私有辅助 ----------

    private void validateTimes(LocalDateTime regStart, LocalDateTime regEnd,
                               java.time.LocalDate compStart, java.time.LocalDate compEnd) {
        if (!regStart.isBefore(regEnd)) {
            throw BusinessException.badRequest("报名开始时间必须早于截止时间");
        }
        if (compStart.isAfter(compEnd)) {
            throw BusinessException.badRequest("比赛首日不能晚于末日");
        }
        if (regEnd.isAfter(compStart.atStartOfDay())) {
            throw BusinessException.badRequest("报名截止不得晚于比赛首日的起始时刻");
        }
    }

    /** 积分方案须为非空数字 JSON 数组 */
    private void validatePointsRule(String pointsRule) {
        try {
            JsonNode node = objectMapper.readTree(pointsRule);
            if (!node.isArray() || node.isEmpty()) {
                throw BusinessException.badRequest("积分方案必须为非空数字数组，如 [9,7,6,5,4,3,2,1]");
            }
            for (JsonNode item : node) {
                if (!item.canConvertToLong() || item.asLong() < 0) {
                    throw BusinessException.badRequest("积分方案必须为非负数字数组");
                }
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw BusinessException.badRequest("积分方案 JSON 格式错误");
        }
    }

    private MeetVO toVO(SportsMeet meet) {
        MeetVO vo = new MeetVO();
        vo.setId(meet.getId());
        vo.setName(meet.getName());
        vo.setRegistrationStart(meet.getRegistrationStart());
        vo.setRegistrationEnd(meet.getRegistrationEnd());
        vo.setCompetitionStart(meet.getCompetitionStart());
        vo.setCompetitionEnd(meet.getCompetitionEnd());
        vo.setMaxEventsPerAthlete(meet.getMaxEventsPerAthlete());
        vo.setPointsRule(meet.getPointsRule());
        vo.setStatus(meet.getStatus());
        vo.setActiveFlag(meet.getActiveFlag());
        vo.setScheduleStatus(meet.getScheduleStatus());
        vo.setScheduleVersion(meet.getScheduleVersion());
        return vo;
    }
}
