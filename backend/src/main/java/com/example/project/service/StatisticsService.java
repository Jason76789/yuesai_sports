package com.example.project.service;

import com.example.project.vo.StatisticsVO;
import com.example.project.vo.StandingsVO;

import java.util.List;

/**
 * 统计服务：报名统计（热点缓存 TTL 30s）/ 审核分布（按角色过滤查库）/ 团体积分。
 */
public interface StatisticsService {

    /** 报名统计 + 审核分布（管理员全部、领队本院、运动员本人） */
    StatisticsVO overview(Long meetId);

    /** 团体积分：按已发布 NORMAL 成绩按院系汇总，无成绩院系补 0 */
    List<StandingsVO> standings(Long meetId);
}
