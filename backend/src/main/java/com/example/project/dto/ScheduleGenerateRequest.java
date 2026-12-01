package com.example.project.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * 赛程生成/发布/撤销请求：携带当前 scheduleVersion，版本过期返回 409。
 */
@Data
public class ScheduleGenerateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "scheduleVersion 不能为空")
    private Integer scheduleVersion;
}
