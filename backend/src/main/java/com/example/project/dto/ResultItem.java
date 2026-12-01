package com.example.project.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 单条成绩项：NORMAL score 必填且 > 0 且最多 3 位小数；DNS/FOUL score 必须为空。
 */
@Data
public class ResultItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "报名 ID 不能为空")
    private Long registrationId;

    @NotBlank(message = "成绩状态不能为空")
    @Pattern(regexp = "NORMAL|DNS|FOUL", message = "成绩状态不合法")
    private String status;

    @Positive(message = "成绩必须大于 0")
    @Digits(integer = 9, fraction = 3, message = "成绩最多 3 位小数")
    private BigDecimal score;
}
