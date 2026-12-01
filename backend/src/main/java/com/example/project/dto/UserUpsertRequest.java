package com.example.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 账号创建/编辑请求。运动员 studentNo/gender/departmentId 必填；
 * 其他角色 studentNo/gender 保持空（空串统一转 NULL）。
 */
@Data
public class UserUpsertRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "用户名不能为空")
    @Size(max = 50, message = "用户名不能超过 50 字")
    @Pattern(regexp = "^[A-Za-z0-9_]+$", message = "用户名仅允许字母、数字与下划线")
    private String username;

    @NotBlank(message = "姓名不能为空")
    @Size(max = 50, message = "姓名不能超过 50 字")
    private String realName;

    @NotBlank(message = "角色不能为空")
    @Pattern(regexp = "ATHLETE|LEADER|ADMIN", message = "角色不合法")
    private String role;

    /** 运动员必填且唯一，其他角色保持空 */
    @Size(max = 30, message = "学号不能超过 30 字")
    private String studentNo;

    @Pattern(regexp = "MALE|FEMALE", message = "性别组别不合法")
    private String gender;

    /** 运动员、领队必填；管理员可空 */
    private Long departmentId;

    @Size(max = 20, message = "手机号不能超过 20 位")
    private String phone;

    /** 停用标记（编辑时使用） */
    private Integer enabled;
}
