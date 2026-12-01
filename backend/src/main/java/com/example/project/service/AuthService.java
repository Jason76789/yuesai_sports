package com.example.project.service;

import com.example.project.dto.ChangePasswordRequest;
import com.example.project.dto.LoginRequest;
import com.example.project.vo.LoginVO;
import com.example.project.vo.UserVO;

/**
 * 认证服务：登录/登出/当前用户/改密。
 */
public interface AuthService {

    /** 登录：BCrypt 校验 + 写 Redis 登录键（TTL 7200），失败统一 401，Redis 不可用 503 */
    LoginVO login(LoginRequest request);

    /** 登出：删除当前 jti 登录键；失败返回 503 */
    void logout(String jti);

    /** 当前登录用户信息（角色/院系以数据库当前值为准） */
    UserVO me();

    /** 修改密码：校验旧密码后更新并递增 auth_version，旧令牌全部失效 */
    void changePassword(ChangePasswordRequest request);
}
