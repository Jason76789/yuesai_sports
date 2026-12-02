package com.example.project.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 竞赛项目：一届运动会下的具体项目与组别。
 */
@Data
@TableName("event")
public class Event implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long meetId;

    /** 项目名称，如 100米 */
    private String name;

    /** MALE / FEMALE */
    private String genderGroup;

    /** TRACK / FIELD */
    private String type;

    /** 总有效报名上限 */
    private Integer totalLimit;

    /** 每院有效报名上限 */
    private Integer departmentLimit;

    /** 每组人数（分组依据） */
    private Integer groupCapacity;

    /** 预计开始（报名冲突校验用） */
    private LocalDateTime expectedStart;

    /** 预计结束 */
    private LocalDateTime expectedEnd;

    /** SECOND / METER */
    private String scoreUnit;

    /** ASC 小值优先 / DESC 大值优先 */
    private String rankingDirection;

    /** 历史纪录，无基准为 NULL */
    private BigDecimal recordValue;

    /** 纪录来源及年份 */
    private String recordNote;

    /** DRAFT / PUBLISHED / NOT_REQUIRED */
    private String resultStatus;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
