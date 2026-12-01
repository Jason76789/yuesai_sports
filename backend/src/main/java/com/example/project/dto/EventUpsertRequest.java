package com.example.project.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 项目创建/编辑请求：type 决定 scoreUnit 与 rankingDirection（不向管理员暴露任意组合）。
 */
@Data
public class EventUpsertRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "项目名称不能为空")
    @Size(max = 100, message = "项目名称不能超过 100 字")
    private String name;

    @NotBlank(message = "组别不能为空")
    @Pattern(regexp = "MALE|FEMALE", message = "性别组别不合法")
    private String genderGroup;

    @NotBlank(message = "项目类型不能为空")
    @Pattern(regexp = "TRACK|FIELD", message = "项目类型不合法")
    private String type;

    @NotNull(message = "总名额不能为空")
    @Positive(message = "总名额必须为正整数")
    private Integer totalLimit;

    @NotNull(message = "每院名额不能为空")
    @Positive(message = "每院名额必须为正整数")
    private Integer departmentLimit;

    @NotNull(message = "每组人数不能为空")
    @Min(value = 1, message = "每组人数必须大于 0")
    @Max(value = 24, message = "每组人数不能超过 24")
    private Integer groupCapacity;

    @NotNull(message = "预计开始时间不能为空")
    private LocalDateTime expectedStart;

    @NotNull(message = "预计结束时间不能为空")
    private LocalDateTime expectedEnd;

    /** 历史纪录，可空 */
    @Digits(integer = 9, fraction = 3, message = "纪录最多 3 位小数")
    private BigDecimal recordValue;

    @Size(max = 200, message = "纪录说明不能超过 200 字")
    private String recordNote;
}
