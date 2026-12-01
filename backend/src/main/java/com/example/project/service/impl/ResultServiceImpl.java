package com.example.project.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.project.common.BusinessException;
import com.example.project.common.ResultCode;
import com.example.project.common.enums.ActionType;
import com.example.project.common.enums.BusinessType;
import com.example.project.common.enums.EventResultStatus;
import com.example.project.common.enums.MeetStatus;
import com.example.project.common.enums.ScheduleStatus;
import com.example.project.common.enums.ScoreState;
import com.example.project.dto.ResultBatchSaveRequest;
import com.example.project.dto.ResultItem;
import com.example.project.dto.ResultUnpublishRequest;
import com.example.project.entity.Event;
import com.example.project.entity.OperationLog;
import com.example.project.entity.ResultEntity;
import com.example.project.entity.SportsMeet;
import com.example.project.mapper.EventMapper;
import com.example.project.mapper.OperationLogMapper;
import com.example.project.mapper.ResultMapper;
import com.example.project.mapper.ScheduleMemberMapper;
import com.example.project.mapper.SportsMeetMapper;
import com.example.project.service.ResultService;
import com.example.project.service.support.MeetLockTemplate;
import com.example.project.service.support.RankingCalculator;
import com.example.project.vo.ResultVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 成绩服务实现：批量全成/全回滚、竞赛排名与并列积分（BigDecimal，HALF_UP 4 位）、
 * 破纪录严格优于、DNS/FOUL 处理、撤销→修改→重发三步日志。
 */
@Slf4j
@Service
public class ResultServiceImpl implements ResultService {

    private final ResultMapper resultMapper;

    private final EventMapper eventMapper;

    private final SportsMeetMapper sportsMeetMapper;

    private final ScheduleMemberMapper scheduleMemberMapper;

    private final OperationLogMapper operationLogMapper;

    private final MeetLockTemplate meetLockTemplate;

    private final ObjectMapper objectMapper;

    public ResultServiceImpl(ResultMapper resultMapper,
                             EventMapper eventMapper,
                             SportsMeetMapper sportsMeetMapper,
                             ScheduleMemberMapper scheduleMemberMapper,
                             OperationLogMapper operationLogMapper,
                             MeetLockTemplate meetLockTemplate,
                             ObjectMapper objectMapper) {
        this.resultMapper = resultMapper;
        this.eventMapper = eventMapper;
        this.sportsMeetMapper = sportsMeetMapper;
        this.scheduleMemberMapper = scheduleMemberMapper;
        this.operationLogMapper = operationLogMapper;
        this.meetLockTemplate = meetLockTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<ResultVO> published(Long eventId) {
        Event event = eventMapper.selectById(eventId);
        if (event == null) {
            throw BusinessException.notFound("项目不存在");
        }
        // 对外可见性由 event.result_status 决定
        if (!EventResultStatus.PUBLISHED.name().equals(event.getResultStatus())) {
            return List.of();
        }
        return resultMapper.selectEventResultVOs(eventId);
    }

    @Override
    public List<ResultVO> adminList(Long eventId) {
        Event event = eventMapper.selectById(eventId);
        if (event == null) {
            throw BusinessException.notFound("项目不存在");
        }
        return resultMapper.selectEventResultVOs(eventId);
    }

    @Override
    public void saveBatch(Long eventId, ResultBatchSaveRequest request) {
        Long adminId = com.example.project.common.SecurityUtils.currentUserId();
        Event event = eventMapper.selectById(eventId);
        if (event == null) {
            throw BusinessException.notFound("项目不存在");
        }
        meetLockTemplate.executeWithMeetLock(event.getMeetId(), meet -> {
            Event lockedEvent = eventMapper.selectForUpdate(eventId);
            doSaveBatch(meet, lockedEvent, request, adminId);
            return null;
        });
    }

    /** 锁内批量保存（赛事行锁 + 项目行锁） */
    private void doSaveBatch(SportsMeet meet, Event event, ResultBatchSaveRequest request, Long adminId) {
        // 前提：RUNNING + 赛程已发布；FINISHED 禁改；已发布成绩不可直接改
        if (!MeetStatus.RUNNING.name().equals(meet.getStatus())) {
            throw BusinessException.conflict("仅比赛进行中（RUNNING）可录入成绩");
        }
        if (!ScheduleStatus.PUBLISHED.name().equals(meet.getScheduleStatus())) {
            throw BusinessException.conflict("正式赛程未发布，不可录入成绩");
        }
        if (EventResultStatus.PUBLISHED.name().equals(event.getResultStatus())) {
            throw BusinessException.conflict("该项目成绩已发布，如需更正请先撤销发布");
        }

        List<ResultItem> items = request.getItems();
        // 同批不允许重复 registrationId
        Set<Long> seen = new HashSet<>();
        for (ResultItem item : items) {
            if (!seen.add(item.getRegistrationId())) {
                throw BusinessException.badRequest("同批存在重复的参赛者：" + item.getRegistrationId());
            }
            validateItem(item);
        }
        // 仅接受本项目已编排参赛者
        List<Long> scheduledIds = scheduleMemberMapper.selectRegistrationIdsByEvent(event.getId());
        Set<Long> scheduledSet = new HashSet<>(scheduledIds);
        for (ResultItem item : items) {
            if (!scheduledSet.contains(item.getRegistrationId())) {
                throw BusinessException.badRequest(
                        "参赛者 " + item.getRegistrationId() + " 未被编排入该项目赛程");
            }
        }

        // 整批 UPSERT 草稿成绩（同事务，异常全回滚），逐条记录 UPDATE 前后值
        LocalDateTime now = LocalDateTime.now();
        for (ResultItem item : items) {
            ResultEntity existing = resultMapper.selectOne(
                    Wrappers.<ResultEntity>lambdaQuery()
                            .eq(ResultEntity::getRegistrationId, item.getRegistrationId()));
            String before = existing == null ? null : itemJson(existing.getRegistrationId(),
                    existing.getStatus(), existing.getScore());
            ResultEntity toSave = new ResultEntity();
            if (existing != null) {
                toSave.setId(existing.getId());
            }
            toSave.setRegistrationId(item.getRegistrationId());
            toSave.setStatus(item.getStatus());
            toSave.setScore(item.getScore());
            toSave.setRecordedBy(adminId);
            toSave.setRecordedAt(now);
            if (existing != null) {
                resultMapper.updateById(toSave);
            } else {
                resultMapper.insert(toSave);
            }
            writeResultLog(meet.getId(), event.getId(), ActionType.UPDATE, adminId, null,
                    before, itemJson(item.getRegistrationId(), item.getStatus(), item.getScore()));
        }
    }

    @Override
    public void publish(Long eventId) {
        Long adminId = com.example.project.common.SecurityUtils.currentUserId();
        Event event = eventMapper.selectById(eventId);
        if (event == null) {
            throw BusinessException.notFound("项目不存在");
        }
        meetLockTemplate.executeWithMeetLock(event.getMeetId(), meet -> {
            Event lockedEvent = eventMapper.selectForUpdate(eventId);
            if (!MeetStatus.RUNNING.name().equals(meet.getStatus())) {
                throw BusinessException.conflict("仅比赛进行中（RUNNING）可发布成绩");
            }
            if (!ScheduleStatus.PUBLISHED.name().equals(meet.getScheduleStatus())) {
                throw BusinessException.conflict("正式赛程未发布，不可发布成绩");
            }
            if (EventResultStatus.PUBLISHED.name().equals(lockedEvent.getResultStatus())) {
                throw BusinessException.conflict("该项目成绩已发布");
            }
            if (EventResultStatus.NOT_REQUIRED.name().equals(lockedEvent.getResultStatus())) {
                throw BusinessException.conflict("该项目无参赛者，无需发布成绩");
            }

            // 核查每个已编排报名恰好一条成绩
            List<Long> scheduledIds = scheduleMemberMapper.selectRegistrationIdsByEvent(eventId);
            if (scheduledIds.isEmpty()) {
                throw BusinessException.conflict("该项目无已编排参赛者，不可发布成绩");
            }
            List<ResultEntity> results = resultMapper.selectByRegistrationIds(scheduledIds);
            Set<Long> withResults = results.stream()
                    .map(ResultEntity::getRegistrationId).collect(Collectors.toSet());
            if (withResults.size() != scheduledIds.size() || withResults.size() != results.size()) {
                throw BusinessException.conflict("仍有参赛者未录入成绩状态，不能发布");
            }

            // 计算排名/积分/纪录并持久化（同事务）
            List<BigDecimal> pointsRule = parsePointsRule(meet.getPointsRule());
            Map<Long, RankingCalculator.RankOutcome> outcomes = RankingCalculator.calculate(
                    lockedEvent.getRankingDirection(), lockedEvent.getRecordValue(),
                    pointsRule, results);
            for (ResultEntity result : results) {
                RankingCalculator.RankOutcome outcome =
                        outcomes.get(result.getRegistrationId());
                if (outcome == null) {
                    throw new BusinessException(ResultCode.INTERNAL, "排名计算异常，请重试");
                }
                ResultEntity update = new ResultEntity();
                update.setId(result.getId());
                update.setRankNo(outcome.getRankNo());
                update.setPoints(outcome.getPoints());
                update.setRecordBroken(outcome.getRecordBroken());
                resultMapper.updateById(update);
            }

            Event eventUpdate = new Event();
            eventUpdate.setId(eventId);
            eventUpdate.setResultStatus(EventResultStatus.PUBLISHED.name());
            eventMapper.updateById(eventUpdate);
            writeResultLog(meet.getId(), eventId, ActionType.PUBLISH, adminId, null, null,
                    String.format("{\"eventId\":%d,\"publishedCount\":%d}", eventId, results.size()));
            return null;
        });
    }

    @Override
    public void unpublish(Long eventId, ResultUnpublishRequest request) {
        Long adminId = com.example.project.common.SecurityUtils.currentUserId();
        Event event = eventMapper.selectById(eventId);
        if (event == null) {
            throw BusinessException.notFound("项目不存在");
        }
        meetLockTemplate.executeWithMeetLock(event.getMeetId(), meet -> {
            Event lockedEvent = eventMapper.selectForUpdate(eventId);
            if (!MeetStatus.RUNNING.name().equals(meet.getStatus())) {
                throw BusinessException.conflict("仅比赛进行中（RUNNING）可撤销成绩发布");
            }
            if (!EventResultStatus.PUBLISHED.name().equals(lockedEvent.getResultStatus())) {
                throw BusinessException.conflict("该项目成绩未发布，无需撤销");
            }
            // 清空名次/积分/纪录标记，保留原始成绩为草稿
            List<Long> scheduledIds = scheduleMemberMapper.selectRegistrationIdsByEvent(eventId);
            if (!scheduledIds.isEmpty()) {
                List<ResultEntity> results = resultMapper.selectByRegistrationIds(scheduledIds);
                for (ResultEntity result : results) {
                    ResultEntity update = new ResultEntity();
                    update.setId(result.getId());
                    update.setRankNo(null);
                    update.setPoints(BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP));
                    update.setRecordBroken(0);
                    resultMapper.updateById(update);
                }
            }
            Event eventUpdate = new Event();
            eventUpdate.setId(eventId);
            eventUpdate.setResultStatus(EventResultStatus.DRAFT.name());
            eventMapper.updateById(eventUpdate);
            // UNPUBLISH 日志保留原因；后续 UPDATE / PUBLISH 分步写日志，不跨请求继承原因
            writeResultLog(meet.getId(), eventId, ActionType.UNPUBLISH, adminId,
                    request.getReason(), null, null);
            return null;
        });
    }

    // ---------- 私有辅助 ----------

    /** 单条成绩项静态校验 */
    private void validateItem(ResultItem item) {
        if (ScoreState.NORMAL.name().equals(item.getStatus())) {
            if (item.getScore() == null || item.getScore().compareTo(BigDecimal.ZERO) <= 0) {
                throw BusinessException.badRequest("正常成绩必须大于 0");
            }
            if (item.getScore().stripTrailingZeros().scale() > 3) {
                throw BusinessException.badRequest("成绩最多保留 3 位小数");
            }
        } else if (item.getScore() != null) {
            throw BusinessException.badRequest("缺赛/犯规成绩必须为空");
        }
    }

    /** 解析积分方案 JSON 数组 */
    private List<BigDecimal> parsePointsRule(String pointsRule) {
        try {
            JsonNode node = objectMapper.readTree(pointsRule);
            List<BigDecimal> rule = new ArrayList<>();
            if (node.isArray()) {
                node.forEach(item -> rule.add(BigDecimal.valueOf(item.asDouble())));
            }
            return rule;
        } catch (Exception e) {
            throw new BusinessException(ResultCode.INTERNAL, "积分方案解析失败，请检查赛事配置");
        }
    }

    private String itemJson(Long registrationId, String status, BigDecimal score) {
        return String.format("{\"registrationId\":%d,\"status\":\"%s\",\"score\":%s}",
                registrationId, status, score == null ? "null" : score.toPlainString());
    }

    private void writeResultLog(Long meetId, Long eventId, ActionType action, Long operatorId,
                                String reason, String beforeData, String afterData) {
        OperationLog log1 = new OperationLog();
        log1.setMeetId(meetId);
        log1.setBusinessType(BusinessType.RESULT.name());
        log1.setBusinessId(eventId);
        log1.setAction(action.name());
        log1.setOperatorId(operatorId);
        log1.setReason(reason);
        log1.setBeforeData(beforeData);
        log1.setAfterData(afterData);
        operationLogMapper.insert(log1);
    }
}
