package com.example.project.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.project.common.BusinessException;
import com.example.project.common.enums.EventType;
import com.example.project.common.enums.ScheduleStatus;
import com.example.project.dto.VenueUpsertRequest;
import com.example.project.entity.Event;
import com.example.project.entity.EventSlot;
import com.example.project.entity.ScheduleGroup;
import com.example.project.entity.SportsMeet;
import com.example.project.entity.Venue;
import com.example.project.mapper.EventMapper;
import com.example.project.mapper.EventSlotMapper;
import com.example.project.mapper.ScheduleGroupMapper;
import com.example.project.mapper.SportsMeetMapper;
import com.example.project.mapper.VenueMapper;
import com.example.project.service.VenueService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 场地服务实现：编辑/停用（无删除）；道数减少校验关联项目，不破坏已发布赛程。
 */
@Slf4j
@Service
public class VenueServiceImpl implements VenueService {

    private final VenueMapper venueMapper;

    private final EventSlotMapper eventSlotMapper;

    private final EventMapper eventMapper;

    private final ScheduleGroupMapper scheduleGroupMapper;

    private final SportsMeetMapper sportsMeetMapper;

    public VenueServiceImpl(VenueMapper venueMapper,
                            EventSlotMapper eventSlotMapper,
                            EventMapper eventMapper,
                            ScheduleGroupMapper scheduleGroupMapper,
                            SportsMeetMapper sportsMeetMapper) {
        this.venueMapper = venueMapper;
        this.eventSlotMapper = eventSlotMapper;
        this.eventMapper = eventMapper;
        this.scheduleGroupMapper = scheduleGroupMapper;
        this.sportsMeetMapper = sportsMeetMapper;
    }

    @Override
    public List<Venue> list() {
        return venueMapper.selectList(Wrappers.<Venue>lambdaQuery().orderByAsc(Venue::getId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Venue create(VenueUpsertRequest request) {
        validateVenue(request, null);
        Venue venue = new Venue();
        applyRequest(venue, request);
        venue.setEnabled(1);
        venueMapper.insert(venue);
        return venue;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Venue update(Long id, VenueUpsertRequest request) {
        Venue existing = venueMapper.selectById(id);
        if (existing == null) {
            throw BusinessException.notFound("场地不存在");
        }
        validateVenue(request, id);

        // 道数减少须校验关联项目，不能破坏已发布赛程
        if (EventType.TRACK.name().equals(request.getType()) && request.getLaneCount() != null
                && existing.getLaneCount() != null && request.getLaneCount() < existing.getLaneCount()) {
            checkLaneReduction(id, request.getLaneCount());
        }

        Venue update = new Venue();
        update.setId(id);
        update.setName(request.getName().trim());
        update.setType(request.getType());
        update.setLaneCount(EventType.FIELD.name().equals(request.getType()) ? null : request.getLaneCount());
        update.setLocation(request.getLocation());
        if (request.getEnabled() != null) {
            update.setEnabled(request.getEnabled());
        }
        venueMapper.updateById(update);
        return venueMapper.selectById(id);
    }

    // ---------- 私有辅助 ----------

    private void validateVenue(VenueUpsertRequest request, Long excludeId) {
        Venue sameName = venueMapper.selectOne(Wrappers.<Venue>lambdaQuery()
                .eq(Venue::getName, request.getName().trim()));
        if (sameName != null && !sameName.getId().equals(excludeId)) {
            throw BusinessException.conflict("场地名称已存在");
        }
        if (EventType.TRACK.name().equals(request.getType())
                && (request.getLaneCount() == null || request.getLaneCount() < 1)) {
            throw BusinessException.badRequest("径赛场地必须填写正整数道数");
        }
    }

    /** 道数减少校验：引用该场地的径赛项目，若其每组人数 > 新道数则拒绝；已发布赛程的项目一律拒绝 */
    private void checkLaneReduction(Long venueId, Integer newLaneCount) {
        List<EventSlot> slots = eventSlotMapper.selectList(Wrappers.<EventSlot>lambdaQuery()
                .eq(EventSlot::getVenueId, venueId));
        if (slots.isEmpty()) {
            return;
        }
        List<Long> eventIds = slots.stream().map(EventSlot::getEventId).distinct().toList();
        for (Event event : eventMapper.selectBatchIds(eventIds)) {
            if (!EventType.TRACK.name().equals(event.getType())) {
                continue;
            }
            SportsMeet meet = sportsMeetMapper.selectById(event.getMeetId());
            if (meet != null && ScheduleStatus.PUBLISHED.name().equals(meet.getScheduleStatus())) {
                throw BusinessException.conflict(
                        String.format("项目[%s]所属赛事已发布正式赛程，不能减少该场地道数", event.getName()));
            }
            if (event.getGroupCapacity() != null && event.getGroupCapacity() > newLaneCount) {
                throw BusinessException.conflict(
                        String.format("项目[%s]每组 %d 人，超过新道数 %d", event.getName(),
                                event.getGroupCapacity(), newLaneCount));
            }
        }
    }

    private void applyRequest(Venue venue, VenueUpsertRequest request) {
        venue.setName(request.getName().trim());
        venue.setType(request.getType());
        venue.setLaneCount(EventType.FIELD.name().equals(request.getType()) ? null : request.getLaneCount());
        venue.setLocation(request.getLocation());
    }
}
