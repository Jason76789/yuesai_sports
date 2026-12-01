package com.example.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 公告创建/编辑请求：status 决定草稿或直接发布。
 */
@Data
public class AnnouncementUpsertRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "公告标题不能为空")
    @Size(max = 200, message = "公告标题不能超过 200 字")
    private String title;

    @NotBlank(message = "公告内容不能为空")
    @Size(max = 10000, message = "公告内容不能超过 10000 字")
    private String content;

    @Pattern(regexp = "DRAFT|PUBLISHED", message = "公告状态不合法")
    private String status = "DRAFT";
}
