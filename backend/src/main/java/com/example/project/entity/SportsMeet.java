package com.example.project.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 运动会（一届赛事）。active_flag 为 STORED 生成列，只读，保证单活动赛事。
 */
@Data
@TableName("sports_meet")
public class SportsMeet implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    /** 报名开始（含） */
    private LocalDateTime registrationStart;

    /** 报名截止（不含） */
    private LocalDateTime registrationEnd;

    private LocalDate competitionStart;

    private LocalDate competitionEnd;

    /** 每名运动员兼项上限 */
    private Integer maxEventsPerAthlete;

    /** 积分方案 JSON 数组字符串，如 [9,7,6,5,4,3,2,1] */
    private String pointsRule;

    /** DRAFT / REGISTRATION / CLOSED / RUNNING / FINISHED */
    private String status;

    /** STORED 生成列：活动状态为 1，其余为 NULL；只读，插入/更新时忽略 */
    @TableField(insertStrategy = FieldStrategy.NEVER, updateStrategy = FieldStrategy.NEVER)
    private Integer activeFlag;

    /** NONE / DRAFT / PUBLISHED */
    private String scheduleStatus;

    /** 生成、调整、发布、撤销均递增 */
    private Integer scheduleVersion;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
