package com.example.project.common.enums;

/**
 * 赛事状态：DRAFT→REGISTRATION→CLOSED→RUNNING→FINISHED（另有 RUNNING→CLOSED 有限回退）。
 */
public enum MeetStatus {
    DRAFT, REGISTRATION, CLOSED, RUNNING, FINISHED
}
