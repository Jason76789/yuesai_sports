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
 * 成绩（对应表 result，类名避开与 common.Result 重名）。
 * 项目/赛事/院系经报名关系取得；对外可见性由 event.result_status 决定。
 */
@Data
@TableName("result")
public class ResultEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long registrationId;

    /** NORMAL / DNS / FOUL */
    private String status;

    /** 正常必填且 > 0；异常必须为 NULL */
    private BigDecimal score;

    /** 发布时计算，异常状态为空 */
    private Integer rankNo;

    /** 发布时计算，HALF_UP 保留 4 位 */
    private BigDecimal points;

    /** 发布时计算：严格优于历史纪录才置 1 */
    private Integer recordBroken;

    /** 最近录入管理员 */
    private Long recordedBy;

    private LocalDateTime recordedAt;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
