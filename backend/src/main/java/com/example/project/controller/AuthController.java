package com.example.project.controller;

import com.example.project.common.Result;
import com.example.project.common.SecurityUtils;
import com.example.project.dto.ChangePasswordRequest;
import com.example.project.dto.LoginRequest;
import com.example.project.dto.ProfileUpdateRequest;
import com.example.project.service.AuthService;
import com.example.project.service.UserService;
import com.example.project.vo.LoginVO;
import com.example.project.vo.UserVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证与个人资料接口：/auth/**。
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    private final UserService userService;

    public AuthController(AuthService authService, UserService userService) {
        this.authService = authService;
        this.userService = userService;
    }

    /** 登录（唯一免认证接口，SecurityConfig 放行） */
    @PostMapping("/login")
    public Result login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    /** 登出：删除当前 jti 登录键 */
    @PostMapping("/logout")
    public Result logout() {
        authService.logout(SecurityUtils.currentJti());
        return Result.ok("已退出登录", null);
    }

    /** 当前用户信息 */
    @GetMapping("/me")
    public Result me() {
        return Result.ok(authService.me());
    }

    /** 修改本人联系方式 */
    @PutMapping("/profile")
    public Result updateProfile(@Valid @RequestBody ProfileUpdateRequest request) {
        userService.updateProfile(request);
        return Result.ok("联系方式已更新", null);
    }

    /** 修改密码：成功后旧令牌全部失效，前端需清除令牌重新登录 */
    @PutMapping("/password")
    public Result changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(request);
        return Result.ok("密码已修改，请重新登录", null);
    }
}
