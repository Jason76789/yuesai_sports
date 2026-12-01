package com.example.project.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 赛事 VO。
 */
@Data
public class MeetVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String name;

    private LocalDateTime registrationStart;

    private LocalDateTime registrationEnd;

    private LocalDate competitionStart;

    private LocalDate competitionEnd;

    private Integer maxEventsPerAthlete;

    /** 积分方案 JSON 字符串，如 [9,7,6,5,4,3,2,1] */
    private String pointsRule;

    private String status;

    /** 活动标记（生成列），仅活动状态为 1 */
    private Integer activeFlag;

    private String scheduleStatus;

    private Integer scheduleVersion;
}
