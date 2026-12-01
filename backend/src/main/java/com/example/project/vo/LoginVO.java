package com.example.project.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 登录结果 VO。
 */
@Data
public class LoginVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String token;

    private String tokenType;

    /** 有效期（秒） */
    private Long expiresIn;

    private UserVO user;
}
