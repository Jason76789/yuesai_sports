package com.example.project.common;

import com.example.project.config.AuthPrincipal;
import com.example.project.common.enums.Role;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * 从 SecurityContext 获取当前登录用户信息（角色、院系一律以数据库当前值为准，由过滤器写入）。
 */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    /** 获取当前认证主体，未登录抛 401 */
    public static AuthPrincipal getPrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthPrincipal principal) {
            return principal;
        }
        throw BusinessException.unauthorized("未登录或登录已失效");
    }

    /** 当前用户 ID */
    public static Long currentUserId() {
        return getPrincipal().getUserId();
    }

    /** 当前角色（数据库当前值） */
    public static String currentRole() {
        return getPrincipal().getRole();
    }

    /** 当前用户所属院系 ID，管理员可能为 null */
    public static Long currentDepartmentId() {
        return getPrincipal().getDepartmentId();
    }

    /** 当前 jti（退出登录时删除 Redis 键用） */
    public static String currentJti() {
        return getPrincipal().getJti();
    }

    /** 是否管理员 */
    public static boolean isAdmin() {
        return Role.ADMIN.name().equals(currentRole());
    }
}
