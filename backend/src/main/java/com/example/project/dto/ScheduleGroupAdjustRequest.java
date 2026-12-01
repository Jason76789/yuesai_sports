package com.example.project.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 单组调整请求：members 必须与该组原成员集合完全一致，仅允许改 slotId 与 positionNo。
 */
@Data
public class ScheduleGroupAdjustRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "scheduleVersion 不能为空")
    private Integer scheduleVersion;

    /** 新候选时段，可空（保持未安排） */
    private Long slotId;

    @Valid
    @NotEmpty(message = "成员列表不能为空")
    private List<ScheduleMemberAdjust> members;
}
