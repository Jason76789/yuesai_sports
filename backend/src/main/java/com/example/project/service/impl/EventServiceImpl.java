package com.example.project.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.project.common.BusinessException;
import com.example.project.common.enums.EventType;
import com.example.project.common.enums.GenderGroup;
import com.example.project.common.enums.MeetStatus;
import com.example.project.common.enums.RankingDirection;
import com.example.project.common.enums.RegistrationStatus;
import com.example.project.common.enums.ScheduleStatus;
import com.example.project.common.enums.ScoreUnit;
import com.example.project.dto.EventSlotUpsertRequest;
import com.example.project.dto.EventUpsertRequest;
import com.example.project.entity.Event;
import com.example.project.entity.EventSlot;
import com.example.project.entity.Registration;
import com.example.project.entity.ScheduleGroup;
import com.example.project.entity.SportsMeet;
import com.example.project.entity.SysUser;
import com.example.project.entity.Venue;
import com.example.project.mapper.EventMapper;
import com.example.project.mapper.EventSlotMapper;
import com.example.project.mapper.RegistrationMapper;
import com.example.project.mapper.ScheduleGroupMapper;
import com.example.project.mapper.SportsMeetMapper;
import com.example.project.mapper.SysUserMapper;
import com.example.project.mapper.VenueMapper;
import com.example.project.service.CacheService;
import com.example.project.service.EventService;
import com.example.project.service.support.MeetLockTemplate;
import com.example.project.vo.EventVO;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 项目与候选时段配置实现：含状态流转锁定、预计时段/候选块/道数约束。
 */
@Slf4j
@Service
public class EventServiceImpl implements EventService {

    private final EventMapper eventMapper;

    private final EventSlotMapper eventSlotMapper;

    private final SportsMeetMapper sportsMeetMapper;

    private final VenueMapper venueMapper;

    private final RegistrationMapper registrationMapper;

    private final ScheduleGroupMapper scheduleGroupMapper;

    private final SysUserMapper sysUserMapper;

    private final MeetLockTemplate meetLockTemplate;

    private final CacheService cacheService;

    private final ObjectMapper objectMapper;

    public EventServiceImpl(EventMapper eventMapper,
                            EventSlotMapper eventSlotMapper,
                            SportsMeetMapper sportsMeetMapper,
                            VenueMapper venueMapper,
                            RegistrationMapper registrationMapper,
                            ScheduleGroupMapper scheduleGroupMapper,
                            SysUserMapper sysUserMapper,
                            MeetLockTemplate meetLockTemplate,
                            CacheService cacheService,
                            ObjectMapper objectMapper) {
        this.eventMapper = eventMapper;
        this.eventSlotMapper = eventSlotMapper;
        this.sportsMeetMapper = sportsMeetMapper;
        this.venueMapper = venueMapper;
        this.registrationMapper = registrationMapper;
        this.scheduleGroupMapper = scheduleGroupMapper;
        this.sysUserMapper = sysUserMapper;
        this.meetLockTemplate = meetLockTemplate;
        this.cacheService = cacheService;
        this.objectMapper = objectMapper;
    }

    @Override
    public List<EventVO> listByMeet(Long meetId, String genderGroup) {
        ensureMeetVisible(meetId);
        List<Event> events = genderGroup == null || genderGroup.isBlank()
                ? eventMapper.selectByMeetId(meetId)
                : eventMapper.selectByMeetAndGender(meetId, genderGroup);
        return events.stream().map(event -> toVO(event, meetId, null)).collect(Collectors.toList());
    }

    @Override
    public EventVO get(Long id) {
        Event event = eventMapper.selectById(id);
        if (event == null) {
            throw BusinessException.notFound("项目不存在");
        }
        ensureMeetVisible(event.getMeetId());
        return toVO(event, event.getMeetId(), com.example.project.common.SecurityUtils.currentUserId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EventVO create(Long meetId, EventUpsertRequest request) {
        return meetLockTemplate.executeWithMeetLock(meetId, meet -> {
            validateUpsert(meet, request, null);
            Event event = new Event();
            applyRequest(event, meetId, request);
            event.setResultStatus("DRAFT");
            eventMapper.insert(event);
            cacheService.evictStats(meetId);
            return toVO(event, meetId, null);
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EventVO update(Long id, EventUpsertRequest request) {
        Event existing = eventMapper.selectById(id);
        if (existing == null) {
            throw BusinessException.notFound("项目不存在");
        }
        return meetLockTemplate.executeWithMeetLock(existing.getMeetId(), meet -> {
            Event locked = eventMapper.selectForUpdate(id);
            // 正式赛程发布后冻结项目配置
            if (ScheduleStatus.PUBLISHED.name().equals(meet.getScheduleStatus())) {
                throw BusinessException.conflict("正式赛程已发布，项目配置已冻结");
            }
            if ("PUBLISHED".equals(locked.getResultStatus())) {
                throw BusinessException.conflict("项目成绩已发布，不可修改");
            }
            validateUpsert(meet, request, locked);

            // 报名开放后 record_value 锁定
            boolean registrationOpened = !MeetStatus.DRAFT.name().equals(meet.getStatus());
            if (registrationOpened && request.getRecordValue() != null
                    && !Objects.equals(request.getRecordValue(), locked.getRecordValue())) {
                throw BusinessException.conflict("报名已开放，历史纪录不可修改");
            }

            Event update = new Event();
            update.setId(id);
            update.setName(request.getName().trim());
            update.setGenderGroup(request.getGenderGroup());
            update.setTotalLimit(request.getTotalLimit());
            update.setDepartmentLimit(request.getDepartmentLimit());
            update.setGroupCapacity(request.getGroupCapacity());
            update.setExpectedStart(request.getExpectedStart());
            update.setExpectedEnd(request.getExpectedEnd());
            if (!registrationOpened) {
                update.setRecordValue(request.getRecordValue());
                update.setRecordNote(request.getRecordNote());
            }
            eventMapper.updateById(update);

            // 预计时段收窄 / 每组人数调整后，复核全部已有候选块仍合法
            validateSlotsAfterChange(eventMapper.selectById(id));

            // 名额下调不得低于当前有效报名数
            long validCount = registrationMapper.countValidByEvent(id);
            if (request.getTotalLimit() < validCount) {
                throw BusinessException.conflict("总名额不可低于当前有效报名数 " + validCount);
            }
            // 每院名额下限：逐院分布由提交判定保证，此处不阻断
            cacheService.evictStats(meet.getId());
            return toVO(eventMapper.selectById(id), meet.getId(), null);
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Event existing = eventMapper.selectById(id);
        if (existing == null) {
            throw BusinessException.notFound("项目不存在");
        }
        meetLockTemplate.executeWithMeetLock(existing.getMeetId(), meet -> {
            Event locked = eventMapper.selectForUpdate(id);
            if (ScheduleStatus.PUBLISHED.name().equals(meet.getScheduleStatus())) {
                throw BusinessException.conflict("正式赛程已发布，不可删除项目");
            }
            Long regCount = registrationMapper.selectCount(Wrappers.<Registration>lambdaQuery()
                    .eq(Registration::getEventId, id));
            if (regCount != null && regCount > 0) {
                throw BusinessException.conflict("项目已有报名记录，不可删除");
            }
            Long groupCount = scheduleGroupMapper.selectCount(Wrappers.<ScheduleGroup>lambdaQuery()
                    .eq(ScheduleGroup::getEventId, id));
            if (groupCount != null && groupCount > 0) {
                throw BusinessException.conflict("项目已生成赛程分组，不可删除");
            }
            eventSlotMapper.deleteByEventId(id);
            eventMapper.deleteById(id);
            cacheService.evictStats(meet.getId());
            return null;
        });
    }

    @Override
    public List<EventSlot> slotList(Long eventId) {
        ensureEventVisible(eventId);
        return eventSlotMapper.selectByEventId(eventId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createSlot(Long eventId, EventSlotUpsertRequest request) {
        Event event = eventMapper.selectById(eventId);
        if (event == null) {
            throw BusinessException.notFound("项目不存在");
        }
        meetLockTemplate.executeWithMeetLock(event.getMeetId(), meet -> {
            eventMapper.selectForUpdate(eventId);
            if (ScheduleStatus.PUBLISHED.name().equals(meet.getScheduleStatus())) {
                throw BusinessException.conflict("正式赛程已发布，不可调整候选时段");
            }
            Venue venue = validateSlot(event, request, null);
            EventSlot slot = new EventSlot();
            slot.setEventId(eventId);
            slot.setVenueId(venue.getId());
            slot.setStartTime(request.getStartTime());
            slot.setEndTime(request.getEndTime());
            slot.setSortOrder(request.getSortOrder());
            try {
                eventSlotMapper.insert(slot);
            } catch (org.springframework.dao.DuplicateKeyException e) {
                throw BusinessException.conflict("该场地同一时间块的候选时段已存在");
            }
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateSlot(Long slotId, EventSlotUpsertRequest request) {
        EventSlot existing = eventSlotMapper.selectById(slotId);
        if (existing == null) {
            throw BusinessException.notFound("候选时段不存在");
        }
        meetLockTemplate.executeWithMeetLock(existingEventMeet(existing.getEventId()), meet -> {
            Event event = eventMapper.selectForUpdate(existing.getEventId());
            if (ScheduleStatus.PUBLISHED.name().equals(meet.getScheduleStatus())) {
                throw BusinessException.conflict("正式赛程已发布，不可调整候选时段");
            }
            if (isSlotReferenced(slotId)) {
                throw BusinessException.conflict("候选时段已被赛程引用，不可修改");
            }
            validateSlot(event, request, slotId);
            EventSlot update = new EventSlot();
            update.setId(slotId);
            update.setVenueId(request.getVenueId());
            update.setStartTime(request.getStartTime());
            update.setEndTime(request.getEndTime());
            update.setSortOrder(request.getSortOrder());
            try {
                eventSlotMapper.updateById(update);
            } catch (org.springframework.dao.DuplicateKeyException e) {
                throw BusinessException.conflict("该场地同一时间块的候选时段已存在");
            }
            return null;
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteSlot(Long slotId) {
        EventSlot existing = eventSlotMapper.selectById(slotId);
        if (existing == null) {
            throw BusinessException.notFound("候选时段不存在");
        }
        meetLockTemplate.executeWithMeetLock(existingEventMeet(existing.getEventId()), meet -> {
            if (ScheduleStatus.PUBLISHED.name().equals(meet.getScheduleStatus())) {
                throw BusinessException.conflict("正式赛程已发布，不可删除候选时段");
            }
            if (isSlotReferenced(slotId)) {
                throw BusinessException.conflict("候选时段已被赛程引用，不可删除");
            }
            eventSlotMapper.deleteById(slotId);
            return null;
        });
    }

    // ---------- 私有辅助 ----------

    private Long existingEventMeet(Long eventId) {
        Event event = eventMapper.selectById(eventId);
        if (event == null) {
            throw BusinessException.notFound("项目不存在");
        }
        return event.getMeetId();
    }

    private boolean isSlotReferenced(Long slotId) {
        Long count = scheduleGroupMapper.selectCount(Wrappers.<ScheduleGroup>lambdaQuery()
                .eq(ScheduleGroup::getSlotId, slotId));
        return count != null && count > 0;
    }

    /** 项目创建/编辑公共校验 */
    private void validateUpsert(SportsMeet meet, EventUpsertRequest request, Event existing) {
        if (!request.getTotalLimit().equals(request.getDepartmentLimit())
                && request.getDepartmentLimit() > request.getTotalLimit()) {
            throw BusinessException.badRequest("每院名额不能大于总名额");
        }
        if (!request.getExpectedStart().isBefore(request.getExpectedEnd())) {
            throw BusinessException.badRequest("预计开始时间必须早于结束时间");
        }
        if (request.getExpectedStart().toLocalDate().isBefore(meet.getCompetitionStart())
                || request.getExpectedEnd().toLocalDate().isAfter(meet.getCompetitionEnd())) {
            throw BusinessException.badRequest("预计时段必须落在比赛日期范围内");
        }
        // 名称+组别唯一（数据库唯一键兜底，这里给出友好提示）
        Event same = eventMapper.selectOne(Wrappers.<Event>lambdaQuery()
                .eq(Event::getMeetId, meet.getId())
                .eq(Event::getName, request.getName().trim())
                .eq(Event::getGenderGroup, request.getGenderGroup()));
        if (same != null && (existing == null || !same.getId().equals(existing.getId()))) {
            throw BusinessException.conflict("该项目名称与组别的组合已存在");
        }
        // 报名开放后下调名额不得低于当前有效报名数
        if (existing != null && !MeetStatus.DRAFT.name().equals(meet.getStatus())) {
            long validCount = registrationMapper.countValidByEvent(existing.getId());
            if (request.getTotalLimit() < validCount) {
                throw BusinessException.conflict("总名额不可低于当前有效报名数 " + validCount);
            }
        }
    }

    private void applyRequest(Event event, Long meetId, EventUpsertRequest request) {
        event.setMeetId(meetId);
        event.setName(request.getName().trim());
        event.setGenderGroup(request.getGenderGroup());
        event.setType(request.getType());
        event.setTotalLimit(request.getTotalLimit());
        event.setDepartmentLimit(request.getDepartmentLimit());
        event.setGroupCapacity(request.getGroupCapacity());
        event.setExpectedStart(request.getExpectedStart());
        event.setExpectedEnd(request.getExpectedEnd());
        // type 决定单位与排名方向，不暴露任意组合
        if (EventType.TRACK.name().equals(request.getType())) {
            event.setScoreUnit(ScoreUnit.SECOND.name());
            event.setRankingDirection(RankingDirection.ASC.name());
        } else {
            event.setScoreUnit(ScoreUnit.METER.name());
            event.setRankingDirection(RankingDirection.DESC.name());
        }
        event.setRecordValue(request.getRecordValue());
        event.setRecordNote(request.getRecordNote());
    }

    /** 候选块公共校验：场地启用、类型匹配、时间包含于预计区间、径赛道数足够 */
    private Venue validateSlot(Event event, EventSlotUpsertRequest request, Long excludeSlotId) {
        Venue venue = venueMapper.selectById(request.getVenueId());
        if (venue == null) {
            throw BusinessException.badRequest("场地不存在");
        }
        if (venue.getEnabled() == null || venue.getEnabled() != 1) {
            throw BusinessException.badRequest("场地已停用，不可用于新安排");
        }
        if (!venue.getType().equals(event.getType())) {
            throw BusinessException.badRequest("场地类型与项目类型不匹配");
        }
        if (event.getType().equals(EventType.TRACK.name())) {
            if (venue.getLaneCount() == null || venue.getLaneCount() < event.getGroupCapacity()) {
                throw BusinessException.badRequest(
                        String.format("径赛道数不足：场地 %d 道 < 项目每组 %d 人",
                                venue.getLaneCount(), event.getGroupCapacity()));
            }
        }
        if (request.getStartTime().isBefore(event.getExpectedStart())
                || request.getEndTime().isAfter(event.getExpectedEnd())) {
            throw BusinessException.badRequest("候选时段必须完全包含于项目预计区间");
        }
        if (!request.getStartTime().isBefore(request.getEndTime())) {
            throw BusinessException.badRequest("开始时间必须早于结束时间");
        }
        return venue;
    }

    /** 项目配置变更后复核已有候选块：时间包含与道数约束 */
    private void validateSlotsAfterChange(Event event) {
        List<EventSlot> slots = eventSlotMapper.selectByEventId(event.getId());
        for (EventSlot slot : slots) {
            if (slot.getStartTime().isBefore(event.getExpectedStart())
                    || slot.getEndTime().isAfter(event.getExpectedEnd())) {
                throw BusinessException.conflict("存在候选时段超出新的预计区间，请先调整或删除该候选块");
            }
            if (EventType.TRACK.name().equals(event.getType())) {
                Venue venue = venueMapper.selectById(slot.getVenueId());
                if (venue != null && venue.getLaneCount() != null
                        && venue.getLaneCount() < event.getGroupCapacity()) {
                    throw BusinessException.conflict(
                            String.format("场地[%s]道数不足新设置的每组人数", venue.getName()));
                }
            }
        }
    }

    /** 赛事可见性：非管理员不可访问草稿赛事下的项目 */
    private void ensureMeetVisible(Long meetId) {
        SportsMeet meet = sportsMeetMapper.selectById(meetId);
        if (meet == null || (!com.example.project.common.SecurityUtils.isAdmin()
                && MeetStatus.DRAFT.name().equals(meet.getStatus()))) {
            throw BusinessException.notFound("赛事不存在");
        }
    }

    private void ensureEventVisible(Long eventId) {
        Event event = eventMapper.selectById(eventId);
        if (event == null) {
            throw BusinessException.notFound("项目不存在");
        }
        ensureMeetVisible(event.getMeetId());
    }

    /** 组装 EventVO：展示人数读热点缓存；运动员附加可报名判定 */
    private EventVO toVO(Event event, Long meetId, Long currentUserId) {
        EventVO vo = new EventVO();
        vo.setId(event.getId());
        vo.setMeetId(event.getMeetId());
        SportsMeet meet = sportsMeetMapper.selectById(meetId);
        vo.setMeetName(meet == null ? null : meet.getName());
        vo.setName(event.getName());
        vo.setGenderGroup(event.getGenderGroup());
        vo.setType(event.getType());
        vo.setTotalLimit(event.getTotalLimit());
        vo.setDepartmentLimit(event.getDepartmentLimit());
        vo.setGroupCapacity(event.getGroupCapacity());
        vo.setExpectedStart(event.getExpectedStart());
        vo.setExpectedEnd(event.getExpectedEnd());
        vo.setScoreUnit(event.getScoreUnit());
        vo.setRankingDirection(event.getRankingDirection());
        vo.setRecordValue(event.getRecordValue() == null ? null : event.getRecordValue().toPlainString());
        vo.setRecordNote(event.getRecordNote());
        vo.setResultStatus(event.getResultStatus());

        // 展示人数读热点缓存（提交判定不走缓存）
        Long registeredCount = null;
        Map<Long, Long> cachedCounts = readStatsCache(meetId);
        if (cachedCounts != null && cachedCounts.containsKey(event.getId())) {
            registeredCount = cachedCounts.get(event.getId());
        }
        if (registeredCount == null) {
            registeredCount = registrationMapper.countValidByEvent(event.getId());
        }
        vo.setRegisteredCount(registeredCount);

        Long currentDeptId = com.example.project.common.SecurityUtils.currentDepartmentId();
        vo.setDeptRegisteredCount(currentDeptId == null
                ? 0L : registrationMapper.countValidByEventAndDept(event.getId(), currentDeptId));

        vo.setCanRegister(currentUserId == null ? Boolean.FALSE
                : judgeCanRegister(event, meet, currentUserId));
        return vo;
    }

    /** 读取热点缓存中的项目人数映射 */
    @SuppressWarnings("unchecked")
    private Map<Long, Long> readStatsCache(Long meetId) {
        String cached = cacheService.getStats(meetId);
        if (cached == null) {
            return null;
        }
        try {
            Map<String, Object> raw = objectMapper.readValue(cached,
                    new TypeReference<Map<String, Object>>() {
                    });
            Object eventCounts = raw.get("eventCounts");
            if (eventCounts instanceof Map<?, ?> map) {
                Map<Long, Long> counts = new HashMap<>();
                for (Map.Entry<?, ?> entry : map.entrySet()) {
                    counts.put(Long.valueOf(String.valueOf(entry.getKey())),
                            Long.valueOf(String.valueOf(entry.getValue())));
                }
                return counts;
            }
        } catch (Exception e) {
            log.warn("解析统计缓存失败，回源查库: meetId={}", meetId, e);
        }
        return null;
    }

    /** 运动员可报名判定（仅供参考，提交仍全量校验） */
    private Boolean judgeCanRegister(Event event, SportsMeet meet, Long userId) {
        if (!com.example.project.common.SecurityUtils.currentRole()
                .equals("ATHLETE") || !MeetStatus.REGISTRATION.name().equals(meet.getStatus())) {
            return Boolean.FALSE;
        }
        LocalDateTime now = LocalDateTime.now();
        if (now.isBefore(meet.getRegistrationStart()) || !now.isBefore(meet.getRegistrationEnd())) {
            return Boolean.FALSE;
        }
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || user.getGender() == null
                || !user.getGender().equals(event.getGenderGroup())) {
            return Boolean.FALSE;
        }
        if (registrationMapper.countValidByUserAndMeet(userId, meet.getId())
                >= meet.getMaxEventsPerAthlete()) {
            return Boolean.FALSE;
        }
        if (registrationMapper.countValidByEvent(event.getId()) >= event.getTotalLimit()) {
            return Boolean.FALSE;
        }
        if (user.getDepartmentId() != null && registrationMapper
                .countValidByEventAndDept(event.getId(), user.getDepartmentId())
                >= event.getDepartmentLimit()) {
            return Boolean.FALSE;
        }
        // 与其他有效报名预计/实际时段不冲突
        var spans = registrationMapper.selectUserValidSpans(userId, meet.getId());
        for (var span : spans) {
            if (span.getEventId().equals(event.getId())) {
                return Boolean.FALSE;
            }
            LocalDateTime start = span.getActualStart() != null ? span.getActualStart()
                    : span.getExpectedStart();
            LocalDateTime end = span.getActualEnd() != null ? span.getActualEnd()
                    : span.getExpectedEnd();
            if (start.isBefore(event.getExpectedEnd()) && event.getExpectedStart().isBefore(end)) {
                return Boolean.FALSE;
            }
        }
        return Boolean.TRUE;
    }
}
