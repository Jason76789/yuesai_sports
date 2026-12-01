package com.example.project.common.enums;

/**
 * 报名状态机：
 * PENDING_LEADER→PENDING_ADMIN→APPROVED；任一待审状态可 REJECT / WITHDRAW；
 * REJECTED / WITHDRAWN 可重提（复用主记录并清空上轮审核快照）。
 */
public enum RegistrationStatus {
    PENDING_LEADER, PENDING_ADMIN, APPROVED, REJECTED, WITHDRAWN
}
