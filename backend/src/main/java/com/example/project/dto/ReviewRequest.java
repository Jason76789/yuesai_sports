package com.example.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 审核请求：decision 仅允许 APPROVE / REJECT；驳回时 reason 必填（Service 校验）。
 */
@Data
public class ReviewRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "审核决定不能为空")
    @Pattern(regexp = "APPROVE|REJECT", message = "decision 仅允许 APPROVE 或 REJECT")
    private String decision;

    @Size(max = 500, message = "审核意见不能超过 500 字")
    private String reason;
}
