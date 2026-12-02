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
 * 业务操作日志：与业务更新同事务写入；绝不记录密码、JWT 或认证头。
 */
@Data
@TableName("operation_log")
public class OperationLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long meetId;

    /** REGISTRATION / SCHEDULE / RESULT / EVENT */
    private String businessType;

    /** 操作对象编号（多态引用，成绩日志统一取 event.id） */
    private Long businessId;

    /** SUBMIT / WITHDRAW / LEADER_APPROVE / LEADER_REJECT / ADMIN_APPROVE / ADMIN_REJECT /
     *  GENERATE / UPDATE / PUBLISH / UNPUBLISH */
    private String action;

    private Long operatorId;

    /** 驳回、成绩撤销发布时必填 */
    private String reason;

    /** 旧状态 JSON */
    private String beforeData;

    /** 新状态 JSON */
    private String afterData;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
