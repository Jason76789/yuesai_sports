package com.example.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 成绩撤销发布请求：reason 必填，写入 UNPUBLISH 日志。
 */
@Data
public class ResultUnpublishRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "撤销原因不能为空")
    @Size(max = 500, message = "撤销原因不能超过 500 字")
    private String reason;
}
