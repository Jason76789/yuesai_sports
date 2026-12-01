package com.example.project.config;

import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.example.project.common.Result;
import com.example.project.common.ResultCode;
import com.example.project.common.constants.Constants;
import com.example.project.common.enums.Role;
import com.example.project.entity.SysUser;
import com.example.project.mapper.SysUserMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * JWT 认证过滤器：验签 → Redis 登录键 → 数据库账号状态与 auth_version → 写入 SecurityContext。
 * Redis 不可用时返回 503，绝不跳过认证降级放行。
 */
@Slf4j
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenProvider jwtTokenProvider;

    private final StringRedisTemplate stringRedisTemplate;

    private final SysUserMapper sysUserMapper;

    public JwtAuthenticationFilter(JwtTokenProvider jwtTokenProvider,
                                   StringRedisTemplate stringRedisTemplate,
                                   SysUserMapper sysUserMapper) {
        this.jwtTokenProvider = jwtTokenProvider;
        this.stringRedisTemplate = stringRedisTemplate;
        this.sysUserMapper = sysUserMapper;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            // 无令牌：交由授权规则决定（受保护接口将返回 401）
            chain.doFilter(request, response);
            return;
        }
        String token = header.substring(7).trim();
        if (!StringUtils.isNotBlank(token)) {
            chain.doFilter(request, response);
            return;
        }

        Claims claims;
        try {
            claims = jwtTokenProvider.parseToken(token);
        } catch (JwtException | IllegalArgumentException e) {
            SecurityConfig.writeJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                    Result.fail(ResultCode.UNAUTHORIZED, "令牌无效或已过期"));
            return;
        }

        String jti = claims.getId();
        String userId = claims.getSubject();
        Object verClaim = claims.get("ver");
        int tokenVersion = verClaim instanceof Number number ? number.intValue() : -1;

        String loginUserId;
        try {
            loginUserId = stringRedisTemplate.opsForValue().get(jwtTokenProvider.authTokenKey(jti));
        } catch (RuntimeException e) {
            log.error("Redis 认证查询失败，返回503", e);
            SecurityConfig.writeJson(response, HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    Result.fail(ResultCode.SERVICE_UNAVAILABLE));
            return;
        }
        if (loginUserId == null || !loginUserId.equals(userId)) {
            SecurityConfig.writeJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                    Result.fail(ResultCode.UNAUTHORIZED, "登录状态已失效，请重新登录"));
            return;
        }

        SysUser user = sysUserMapper.selectAuthById(Long.valueOf(userId));
        if (user == null || user.getEnabled() == null || user.getEnabled() != 1
                || user.getAuthVersion() == null || user.getAuthVersion() != tokenVersion) {
            SecurityConfig.writeJson(response, HttpServletResponse.SC_UNAUTHORIZED,
                    Result.fail(ResultCode.UNAUTHORIZED, "账号状态已变更，请重新登录"));
            return;
        }

        AuthPrincipal principal = new AuthPrincipal(
                user.getId(), user.getRole(), user.getDepartmentId(), jti);
        String authority = Role.valueOf(user.getRole()).name();
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + authority)));
        SecurityContextHolder.getContext().setAuthentication(authentication);

        chain.doFilter(request, response);
    }
}
