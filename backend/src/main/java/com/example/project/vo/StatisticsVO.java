package com.example.project.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 统计 VO：报名统计 + 审核分布（按角色过滤）+ 积分。
 */
@Data
public class StatisticsVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long meetId;

    private String meetName;

    private Long totalRegistrations;

    private List<EventRegStatVO> eventStats = new ArrayList<>();

    private List<ReviewDistVO> reviewDistribution = new ArrayList<>();

    /**
     * 项目报名统计。
     */
    @Data
    public static class EventRegStatVO implements Serializable {

        private static final long serialVersionUID = 1L;

        private Long eventId;

        private String eventName;

        private String genderGroup;

        private Long registeredCount;
    }

    /**
     * 审核状态分布。
     */
    @Data
    public static class ReviewDistVO implements Serializable {

        private static final long serialVersionUID = 1L;

        private String status;

        private Long count;
    }
}
