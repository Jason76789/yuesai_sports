package com.example.project.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 赛事编辑请求：开放报名后 maxEventsPerAthlete 与 pointsRule 锁定（Service 拒绝修改）。
 */
@Data
public class MeetUpdateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @Size(max = 100, message = "赛事名称不能超过 100 字")
    private String name;

    private LocalDateTime registrationStart;

    private LocalDateTime registrationEnd;

    private LocalDate competitionStart;

    private LocalDate competitionEnd;

    @Min(value = 1, message = "兼项上限必须大于 0")
    @Max(value = 20, message = "兼项上限不能超过 20")
    private Integer maxEventsPerAthlete;

    private String pointsRule;
}
