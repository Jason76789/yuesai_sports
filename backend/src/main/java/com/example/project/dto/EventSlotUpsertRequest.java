package com.example.project.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 候选时段创建/编辑请求：须完全包含于项目预计区间，径赛校验场地道数。
 */
@Data
public class EventSlotUpsertRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "场地不能为空")
    private Long venueId;

    @NotNull(message = "开始时间不能为空")
    private LocalDateTime startTime;

    @NotNull(message = "结束时间不能为空")
    private LocalDateTime endTime;

    @NotNull(message = "排序号不能为空")
    @Min(value = 0, message = "排序号不能为负")
    private Integer sortOrder = 0;
}
