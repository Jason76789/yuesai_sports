package com.example.project.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 项目 VO：规则 + 展示人数（读热点缓存） + 运动员可报名判定。
 */
@Data
public class EventVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long meetId;

    private String meetName;

    private String name;

    private String genderGroup;

    private String type;

    private Integer totalLimit;

    private Integer departmentLimit;

    private Integer groupCapacity;

    private LocalDateTime expectedStart;

    private LocalDateTime expectedEnd;

    private String scoreUnit;

    private String rankingDirection;

    /** 历史纪录字符串 */
    private String recordValue;

    private String recordNote;

    private String resultStatus;

    /** 项目有效报名总数（读缓存） */
    private Long registeredCount;

    /** 当前用户所在院系有效报名数（非运动员/管理员为其默认院系或 0） */
    private Long deptRegisteredCount;

    /** 运动员当前是否可报名（服务端判定，仅供参考，提交仍全量校验） */
    private Boolean canRegister;
}
