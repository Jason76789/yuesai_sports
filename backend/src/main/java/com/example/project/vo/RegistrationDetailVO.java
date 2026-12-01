package com.example.project.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 报名详情 VO：详情 + 审核历史（来自 operation_log）。
 */
@Data
public class RegistrationDetailVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private RegistrationVO registration;

    /** 审核历史（SUBMIT / WITHDRAW / LEADER_APPROVE / ADMIN_REJECT 等动作记录） */
    private java.util.List<OperationLogVO> history = new java.util.ArrayList<>();
}
