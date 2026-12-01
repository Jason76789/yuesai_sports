package com.example.project.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.example.project.common.BusinessException;
import com.example.project.common.constants.Constants;
import com.example.project.common.enums.Role;
import com.example.project.dto.EventRegStatDTO;
import com.example.project.dto.ReviewDistDTO;
import com.example.project.dto.StandingsRowDTO;
import com.example.project.entity.Department;
import com.example.project.entity.SportsMeet;
import com.example.project.mapper.DepartmentMapper;
import com.example.project.mapper.SportsMeetMapper;
import com.example.project.mapper.StatisticsMapper;
import com.example.project.service.StatisticsService;
import com.example.project.vo.StatisticsVO;
import com.example.project.vo.StandingsVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 统计服务实现：报名统计读热点缓存（TTL 30s）；审核分布按角色查库；
 * 团体积分按已发布 NORMAL 成绩实时汇总，无成绩院系补 0。
 */
@Slf4j
@Service
public class StatisticsServiceImpl implements StatisticsService {

    private final StatisticsMapper statisticsMapper;

    private final SportsMeetMapper sportsMeetMapper;

    private final DepartmentMapper departmentMapper;

    private final com.example.project.service.CacheService cacheService;

    private final ObjectMapper objectMapper;

    public StatisticsServiceImpl(StatisticsMapper statisticsMapper,
                                 SportsMeetMapper sportsMeetMapper,
                                 DepartmentMapper departmentMapper,
                                 com.example.project.service.CacheService cacheService,
                                 ObjectMapper objectMapper) {
        this.statisticsMapper = statisticsMapper;
        this.sportsMeetMapper = sportsMeetMapper;
        this.departmentMapper = departmentMapper;
        this.cacheService = cacheService;
        this.objectMapper = objectMapper;
    }

    @Override
    public StatisticsVO overview(Long meetId) {
        SportsMeet meet = sportsMeetMapper.selectById(meetId);
        if (meet == null) {
            throw BusinessException.notFound("赛事不存在");
        }
        StatisticsVO vo = new StatisticsVO();
        vo.setMeetId(meetId);
        vo.setMeetName(meet.getName());

        // 报名统计：优先热点缓存，未命中回源并回写
        String cached = cacheService.getStats(meetId);
        boolean fromCache = false;
        if (cached != null) {
            try {
                StatisticsVO cachedVo = objectMapper.readValue(cached, StatisticsVO.class);
                vo.setTotalRegistrations(cachedVo.getTotalRegistrations());
                vo.setEventStats(cachedVo.getEventStats());
                fromCache = true;
            } catch (Exception e) {
                log.warn("统计缓存反序列化失败，回源查库: meetId={}", meetId, e);
            }
        }
        if (!fromCache) {
            long total = statisticsMapper.selectTotalValidCount(meetId);
            vo.setTotalRegistrations(total);
            List<StatisticsVO.EventRegStatVO> eventStats = new ArrayList<>();
            for (EventRegStatDTO row : statisticsMapper.selectEventRegStats(meetId)) {
                StatisticsVO.EventRegStatVO stat = new StatisticsVO.EventRegStatVO();
                stat.setEventId(row.getEventId());
                stat.setEventName(row.getEventName());
                stat.setGenderGroup(row.getGenderGroup());
                stat.setRegisteredCount(row.getValidCount());
                eventStats.add(stat);
            }
            vo.setEventStats(eventStats);
            writeCache(meetId, vo);
        }

        // 审核分布按角色查库（不缓存）：管理员全部、领队本院、运动员本人
        Long deptId = null;
        Long userId = null;
        String role = com.example.project.common.SecurityUtils.currentRole();
        if (Role.LEADER.name().equals(role)) {
            deptId = com.example.project.common.SecurityUtils.currentDepartmentId();
        } else if (Role.ATHLETE.name().equals(role)) {
            userId = com.example.project.common.SecurityUtils.currentUserId();
        }
        List<StatisticsVO.ReviewDistVO> distribution = new ArrayList<>();
        for (ReviewDistDTO row : statisticsMapper.selectReviewDistribution(meetId, deptId, userId)) {
            StatisticsVO.ReviewDistVO dist = new StatisticsVO.ReviewDistVO();
            dist.setStatus(row.getStatus());
            dist.setCount(row.getCount());
            distribution.add(dist);
        }
        vo.setReviewDistribution(distribution);
        return vo;
    }

    @Override
    public List<StandingsVO> standings(Long meetId) {
        SportsMeet meet = sportsMeetMapper.selectById(meetId);
        if (meet == null) {
            throw BusinessException.notFound("赛事不存在");
        }
        // 明细行：院系 × 项目
        List<StandingsRowDTO> rows = statisticsMapper.selectStandingsRows(meetId);
        Map<Long, StandingsVO> byDept = new LinkedHashMap<>();
        for (StandingsRowDTO row : rows) {
            StandingsVO vo = byDept.computeIfAbsent(row.getDepartmentId(), k -> {
                StandingsVO created = new StandingsVO();
                created.setDepartmentId(row.getDepartmentId());
                created.setDepartmentName(row.getDepartmentName());
                created.setPoints(BigDecimal.ZERO.toPlainString());
                return created;
            });
            StandingsVO.EventPointVO detail = new StandingsVO.EventPointVO();
            detail.setEventName(row.getEventName());
            detail.setPoints(row.getPoints());
            vo.getDetails().add(detail);
        }
        // 合计
        BigDecimal total = BigDecimal.ZERO;
        for (StandingsVO vo : byDept.values()) {
            BigDecimal sum = BigDecimal.ZERO;
            for (StandingsVO.EventPointVO detail : vo.getDetails()) {
                sum = sum.add(detail.getPoints());
            }
            vo.setPoints(sum.setScale(4, java.math.RoundingMode.HALF_UP).toPlainString());
            total = total.add(sum);
        }
        // 无成绩院系补 0（按院系全量列表）
        for (Department department : departmentMapper.selectList(
                Wrappers.<Department>lambdaQuery().orderByAsc(Department::getId))) {
            if (!byDept.containsKey(department.getId())) {
                StandingsVO vo = new StandingsVO();
                vo.setDepartmentId(department.getId());
                vo.setDepartmentName(department.getName());
                vo.setPoints(BigDecimal.ZERO.setScale(4, java.math.RoundingMode.HALF_UP).toPlainString());
                byDept.put(department.getId(), vo);
            }
        }
        // 按积分降序
        List<StandingsVO> result = new ArrayList<>(byDept.values());
        result.sort((a, b) -> {
            BigDecimal pa = a.getDetails().isEmpty() && BigDecimal.ZERO.compareTo(new BigDecimal(a.getPoints())) == 0
                    ? BigDecimal.ZERO : new BigDecimal(a.getPoints());
            BigDecimal pb = new BigDecimal(b.getPoints());
            return pb.compareTo(pa);
        });
        return result;
    }

    /** 写热点缓存（失败仅告警） */
    private void writeCache(Long meetId, StatisticsVO vo) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("totalRegistrations", vo.getTotalRegistrations());
            Map<String, Long> eventCounts = new TreeMap<>();
            for (StatisticsVO.EventRegStatVO stat : vo.getEventStats()) {
                eventCounts.put(String.valueOf(stat.getEventId()), stat.getRegisteredCount());
            }
            payload.put("eventCounts", eventCounts);
            cacheService.putStats(meetId, objectMapper.writeValueAsString(payload));
        } catch (Exception e) {
            log.warn("统计缓存序列化失败: meetId={}", meetId, e);
        }
    }
}
