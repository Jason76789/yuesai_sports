package com.example.project.common.enums;

/**
 * 操作日志动作类型（与 operation_log 的 CHECK 约束一致）。
 */
public enum ActionType {
    SUBMIT, WITHDRAW, LEADER_APPROVE, LEADER_REJECT,
    ADMIN_APPROVE, ADMIN_REJECT, GENERATE, UPDATE, PUBLISH, UNPUBLISH
}
