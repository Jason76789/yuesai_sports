package com.example.project.config;

import lombok.Getter;

import java.io.Serializable;

/**
 * 认证主体：由 JwtAuthenticationFilter 在校验通过后写入 SecurityContext。
 * 角色与院系来自数据库当前值，不信任 JWT 之外的任何请求参数。
 */
@Getter
public class AuthPrincipal implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 用户 ID（即 JWT sub） */
    private final Long userId;

    /** 当前角色：ATHLETE / LEADER / ADMIN */
    private final String role;

    /** 当前院系 ID，管理员可能为 null */
    private final Long departmentId;

    /** 当前令牌 jti，用于退出登录时删除 Redis 键 */
    private final String jti;

    public AuthPrincipal(Long userId, String role, Long departmentId, String jti) {
        this.userId = userId;
        this.role = role;
        this.departmentId = departmentId;
        this.jti = jti;
    }
}
