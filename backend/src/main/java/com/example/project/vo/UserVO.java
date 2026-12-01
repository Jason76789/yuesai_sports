package com.example.project.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户 VO：永不包含密码哈希。
 */
@Data
public class UserVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String username;

    private String realName;

    private String role;

    private Long departmentId;

    private String departmentName;

    private String studentNo;

    private String gender;

    private String phone;

    private Integer enabled;
}
