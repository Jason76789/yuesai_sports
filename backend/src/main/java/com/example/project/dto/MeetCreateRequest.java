package com.example.project.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 赛事创建请求。
 */
@Data
public class MeetCreateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "赛事名称不能为空")
    @Size(max = 100, message = "赛事名称不能超过 100 字")
    private String name;

    @NotNull(message = "报名开始时间不能为空")
    private LocalDateTime registrationStart;

    @NotNull(message = "报名截止时间不能为空")
    private LocalDateTime registrationEnd;

    @NotNull(message = "比赛首日不能为空")
    private LocalDate competitionStart;

    @NotNull(message = "比赛末日不能为空")
    private LocalDate competitionEnd;

    @NotNull(message = "兼项上限不能为空")
    @Min(value = 1, message = "兼项上限必须大于 0")
    @Max(value = 20, message = "兼项上限不能超过 20")
    private Integer maxEventsPerAthlete = 2;

    /** 积分方案 JSON 数组字符串，如 [9,7,6,5,4,3,2,1] */
    @NotBlank(message = "积分方案不能为空")
    private String pointsRule;
}
