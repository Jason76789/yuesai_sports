package com.example.project;

import com.example.project.common.BusinessException;
import com.example.project.config.JwtTokenProvider;
import com.example.project.dto.ChangePasswordRequest;
import com.example.project.dto.LoginRequest;
import com.example.project.entity.SysUser;
import com.example.project.mapper.DepartmentMapper;
import com.example.project.mapper.SysUserMapper;
import com.example.project.service.impl.AuthServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 认证服务单元测试：登录写 Redis 登录键（TTL 7200）、Redis 不可用返回 503、
 * 改密递增 auth_version 使旧令牌失效。
 */
class AuthServiceTest {

    private SysUserMapper sysUserMapper;

    private StringRedisTemplate stringRedisTemplate;

    private ValueOperations<String, String> valueOperations;

    private AuthServiceImpl authService;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        sysUserMapper = mock(SysUserMapper.class);
        DepartmentMapper departmentMapper = mock(DepartmentMapper.class);
        stringRedisTemplate = mock(StringRedisTemplate.class);
        valueOperations = mock(ValueOperations.class);
        when(stringRedisTemplate.opsForValue()).thenReturn(valueOperations);
        JwtTokenProvider jwtTokenProvider = new JwtTokenProvider(
                "unit-test-secret-key-for-jwt-signing-must-be-at-least-32-bytes!!", 7200L);
        authService = new AuthServiceImpl(sysUserMapper, departmentMapper, jwtTokenProvider,
                stringRedisTemplate, passwordEncoder);
    }

    private SysUser activeUser() {
        SysUser user = new SysUser();
        user.setId(10L);
        user.setUsername("athlete_cs01");
        user.setPasswordHash(passwordEncoder.encode("123456"));
        user.setRealName("张晨");
        user.setRole("ATHLETE");
        user.setEnabled(1);
        user.setAuthVersion(0);
        return user;
    }

    @Test
    void loginWritesRedisTokenKeyWithTtl() {
        when(sysUserMapper.selectAuthByUsername("athlete_cs01")).thenReturn(activeUser());

        LoginRequest request = new LoginRequest();
        request.setUsername("athlete_cs01");
        request.setPassword("123456");
        authService.login(request);

        // 验证写 Redis 登录键：auth:token:{jti} = userId，TTL 7200 秒
        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> valueCaptor = ArgumentCaptor.forClass(String.class);
        verify(valueOperations).set(keyCaptor.capture(), valueCaptor.capture(),
                eq(7200L), eq(TimeUnit.SECONDS));
        assertTrue(keyCaptor.getValue().startsWith("auth:token:"));
        assertEquals("10", valueCaptor.getValue());
    }

    @Test
    void wrongPasswordReturns401() {
        when(sysUserMapper.selectAuthByUsername("athlete_cs01")).thenReturn(activeUser());

        LoginRequest request = new LoginRequest();
        request.setUsername("athlete_cs01");
        request.setPassword("wrong-password");
        BusinessException exception = assertThrows(BusinessException.class,
                () -> authService.login(request));
        assertEquals(401, exception.getCode());
    }

    @Test
    void redisUnavailableReturns503() {
        when(sysUserMapper.selectAuthByUsername("athlete_cs01")).thenReturn(activeUser());
        // ValueOperations.set 为 void 方法，使用 doThrow 打桩
        org.mockito.Mockito.doThrow(new RuntimeException("Redis connection refused"))
                .when(valueOperations).set(anyString(), anyString(), anyLong(), eq(TimeUnit.SECONDS));

        LoginRequest request = new LoginRequest();
        request.setUsername("athlete_cs01");
        request.setPassword("123456");
        BusinessException exception = assertThrows(BusinessException.class,
                () -> authService.login(request));
        assertEquals(503, exception.getCode());
    }

    @Test
    void changePasswordBumpsAuthVersionInvalidatingOldTokens() {
        SysUser user = activeUser();
        when(sysUserMapper.selectAuthById(10L)).thenReturn(user);
        when(sysUserMapper.updateById(Mockito.any(SysUser.class))).thenReturn(1);
        mockSecurityContext(10L, "auth-jti-001");

        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setOldPassword("123456");
        request.setNewPassword("newPassword123");

        authService.changePassword(request);

        // 同事务更新：密码哈希 + auth_version 递增 → 旧 JWT 因版本不匹配全部失效
        ArgumentCaptor<SysUser> captor = ArgumentCaptor.forClass(SysUser.class);
        verify(sysUserMapper).updateById(captor.capture());
        assertEquals(1, captor.getValue().getAuthVersion());
        assertTrue(passwordEncoder.matches("newPassword123", captor.getValue().getPasswordHash()));
        // 当前 jti 登录键被立即删除
        verify(stringRedisTemplate).delete(anyString());
    }

    @Test
    void changePasswordRejectsWrongOldPassword() {
        when(sysUserMapper.selectAuthById(10L)).thenReturn(activeUser());
        mockSecurityContext(10L, "auth-jti-002");

        ChangePasswordRequest request = new ChangePasswordRequest();
        request.setOldPassword("not-my-password");
        request.setNewPassword("newPassword123");

        BusinessException exception = assertThrows(BusinessException.class,
                () -> authService.changePassword(request));
        assertEquals(400, exception.getCode());
        verify(sysUserMapper, never()).updateById(Mockito.any(SysUser.class));
    }

    /** 为 SecurityUtils 伪造登录上下文（单元测试用） */
    private void mockSecurityContext(Long userId, String jti) {
        com.example.project.config.AuthPrincipal principal =
                new com.example.project.config.AuthPrincipal(userId, "ATHLETE", 1L, jti);
        org.springframework.security.authentication.UsernamePasswordAuthenticationToken authentication =
                new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                        principal, null, java.util.List.of());
        org.springframework.security.core.context.SecurityContextHolder
                .getContext().setAuthentication(authentication);
    }
}
