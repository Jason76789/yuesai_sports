package com.example.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.io.Serializable;

/**
 * 赛事状态流转请求：仅允许规定的相邻状态及无成绩时 RUNNING→CLOSED。
 */
@Data
public class MeetTransitionRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "目标状态不能为空")
    @Pattern(regexp = "DRAFT|REGISTRATION|CLOSED|RUNNING|FINISHED", message = "目标状态不合法")
    private String targetStatus;
}
