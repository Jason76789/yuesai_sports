package com.example.project.service.impl;

import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.example.project.common.BusinessException;
import com.example.project.common.ResultCode;
import com.example.project.config.JwtTokenProvider;
import com.example.project.dto.ChangePasswordRequest;
import com.example.project.dto.LoginRequest;
import com.example.project.entity.SysUser;
import com.example.project.mapper.DepartmentMapper;
import com.example.project.mapper.SysUserMapper;
import com.example.project.service.AuthService;
import com.example.project.vo.LoginVO;
import com.example.project.vo.UserVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

/**
 * 认证服务实现：JWT + Redis 登录态双校验。
 * 登录写 auth:token:{jti}=userId（TTL ≤ 7200）；改密同事务递增 auth_version；
 * Redis 不可用返回 503，绝不跳过认证降级。
 */
@Slf4j
@Service
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper sysUserMapper;

    private final DepartmentMapper departmentMapper;

    private final JwtTokenProvider jwtTokenProvider;

    private final StringRedisTemplate stringRedisTemplate;

    private final PasswordEncoder passwordEncoder;

    public AuthServiceImpl(SysUserMapper sysUserMapper,
                           DepartmentMapper departmentMapper,
                           JwtTokenProvider jwtTokenProvider,
                           StringRedisTemplate stringRedisTemplate,
                           PasswordEncoder passwordEncoder) {
        this.sysUserMapper = sysUserMapper;
        this.departmentMapper = departmentMapper;
        this.jwtTokenProvider = jwtTokenProvider;
        this.stringRedisTemplate = stringRedisTemplate;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public LoginVO login(LoginRequest request) {
        SysUser user = sysUserMapper.selectAuthByUsername(request.getUsername());
        // 账号不存在与密码错误统一 401，不区分场景
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
        }
        if (user.getEnabled() == null || user.getEnabled() != 1) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "账号已被停用");
        }

        String jti = jwtTokenProvider.newJti();
        String token = jwtTokenProvider.generateToken(user.getId(), jti, user.getAuthVersion());

        // Redis 登录键写入失败 → 503，不返回 token
        try {
            stringRedisTemplate.opsForValue().set(
                    jwtTokenProvider.authTokenKey(jti),
                    String.valueOf(user.getId()),
                    jwtTokenProvider.getExpireSeconds(),
                    TimeUnit.SECONDS);
        } catch (RuntimeException e) {
            log.error("登录写 Redis 登录键失败，返回503", e);
            throw BusinessException.serviceUnavailable("认证服务暂不可用，请稍后重试");
        }

        LoginVO vo = new LoginVO();
        vo.setToken(token);
        vo.setTokenType("Bearer");
        vo.setExpiresIn(jwtTokenProvider.getExpireSeconds());
        vo.setUser(toUserVO(user));
        return vo;
    }

    @Override
    public void logout(String jti) {
        try {
            stringRedisTemplate.delete(jwtTokenProvider.authTokenKey(jti));
        } catch (RuntimeException e) {
            log.error("登出删除 Redis 登录键失败，返回503", e);
            throw BusinessException.serviceUnavailable("认证服务暂不可用，请稍后重试");
        }
    }

    @Override
    public UserVO me() {
        Long userId = com.example.project.common.SecurityUtils.currentUserId();
        SysUser user = sysUserMapper.selectAuthById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "账号不存在");
        }
        return toUserVO(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(ChangePasswordRequest request) {
        Long userId = com.example.project.common.SecurityUtils.currentUserId();
        SysUser user = sysUserMapper.selectAuthById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "账号不存在");
        }
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPasswordHash())) {
            throw BusinessException.badRequest("旧密码不正确");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
            throw BusinessException.badRequest("新密码不能与旧密码相同");
        }
        SysUser update = new SysUser();
        update.setId(userId);
        update.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        update.setAuthVersion(user.getAuthVersion() + 1);
        int rows = sysUserMapper.updateById(update);
        if (rows != 1) {
            throw new BusinessException(ResultCode.INTERNAL, "密码修改失败，请重试");
        }
        // 立即删除当前 jti 登录键；其余旧令牌由 auth_version 校验拦截
        try {
            stringRedisTemplate.delete(jwtTokenProvider.authTokenKey(
                    com.example.project.common.SecurityUtils.currentJti()));
        } catch (RuntimeException e) {
            log.warn("改密后删除当前登录键失败（旧令牌仍会因版本校验失效）", e);
        }
    }

    /** 构建 UserVO（补院系名，不含密码哈希） */
    private UserVO toUserVO(SysUser user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setRealName(user.getRealName());
        vo.setRole(user.getRole());
        vo.setDepartmentId(user.getDepartmentId());
        if (user.getDepartmentId() != null) {
            var department = departmentMapper.selectById(user.getDepartmentId());
            if (department != null) {
                vo.setDepartmentName(department.getName());
            }
        }
        vo.setStudentNo(user.getStudentNo());
        vo.setGender(user.getGender());
        vo.setPhone(StringUtils.isBlank(user.getPhone()) ? null : user.getPhone());
        vo.setEnabled(user.getEnabled());
        return vo;
    }
}
