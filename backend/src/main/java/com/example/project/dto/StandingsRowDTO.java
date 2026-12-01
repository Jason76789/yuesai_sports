package com.example.project.dto;

import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 团体积分明细行（院系 × 项目）。
 */
@Data
public class StandingsRowDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long departmentId;

    private String departmentName;

    private String eventName;

    /** 该院系在该项目已发布 NORMAL 成绩的积分合计 */
    private BigDecimal points;
}
