package com.example.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 院系创建/编辑请求。
 */
@Data
public class DepartmentUpsertRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "院系编号不能为空")
    @Size(max = 30, message = "院系编号不能超过 30 字")
    private String code;

    @NotBlank(message = "院系名称不能为空")
    @Size(max = 100, message = "院系名称不能超过 100 字")
    private String name;

    /** 停用标记（编辑时使用） */
    private Integer enabled;
}
