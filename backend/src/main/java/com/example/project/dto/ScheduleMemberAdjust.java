package com.example.project.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 组内成员调整项：registrationId + 新 positionNo。
 */
@Data
public class ScheduleMemberAdjust implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "报名 ID 不能为空")
    private Long registrationId;

    @NotNull(message = "位置号不能为空")
    @Min(value = 1, message = "位置号必须从 1 开始")
    private Integer positionNo;
}
