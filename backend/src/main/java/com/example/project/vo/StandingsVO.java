package com.example.project.vo;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * 院系积分 VO：按已发布成绩实时汇总。
 */
@Data
public class StandingsVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long departmentId;

    private String departmentName;

    /** 积分字符串（HALF_UP 4 位） */
    private String points;

    /** 按项目明细 */
    private List<EventPointVO> details = new ArrayList<>();

    /**
     * 院系在某项目的积分明细。
     */
    @Data
    public static class EventPointVO implements Serializable {

        private static final long serialVersionUID = 1L;

        private String eventName;

        private BigDecimal points;
    }
}
