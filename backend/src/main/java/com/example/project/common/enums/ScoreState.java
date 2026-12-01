package com.example.project.common.enums;

/**
 * 成绩状态：NORMAL 正常（score 必填且 > 0）/ DNS 缺赛 / FOUL 犯规（score 必须为空）。
 */
public enum ScoreState {
    NORMAL, DNS, FOUL
}
