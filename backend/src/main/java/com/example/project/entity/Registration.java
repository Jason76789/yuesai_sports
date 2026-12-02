package com.example.project.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 报名记录：唯一键 (event_id, user_id)；重提复用主记录并清空上轮审核快照。
 */
@Data
@TableName("registration")
public class Registration implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long eventId;

    private Long userId;

    /** 报名时所属院系快照 */
    private Long departmentId;

    /** PENDING_LEADER / PENDING_ADMIN / APPROVED / REJECTED / WITHDRAWN */
    private String status;

    /** 当前一轮初审人员 */
    private Long leaderReviewerId;

    private LocalDateTime leaderReviewTime;

    /** 初审意见，驳回必填 */
    private String leaderOpinion;

    /** 当前一轮复核人员 */
    private Long adminReviewerId;

    private LocalDateTime adminReviewTime;

    /** 复核意见，驳回必填 */
    private String adminOpinion;

    /** 本轮提交时间 */
    private LocalDateTime submittedAt;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
