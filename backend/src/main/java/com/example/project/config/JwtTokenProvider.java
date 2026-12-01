package com.example.project.config;

import com.example.project.common.constants.Constants;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.UUID;

/**
 * JWT 签发与解析：HS256，claim 仅 sub(userId)、jti、ver(auth_version)、iat、exp。
 * 固定有效期 7200 秒，不做刷新令牌；不放姓名/院系/角色/密码等敏感信息。
 */
@Component
public class JwtTokenProvider {

    private final SecretKey secretKey;

    private final long expireSeconds;

    public JwtTokenProvider(@Value("${jwt.secret}") String secret,
                            @Value("${jwt.expire-seconds:7200}") long expireSeconds) {
        this.secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expireSeconds = expireSeconds;
    }

    /**
     * 签发令牌。
     *
     * @param userId      用户 ID（写入 sub）
     * @param jti         令牌唯一 ID（Redis 登录键后缀）
     * @param authVersion 签发时的账号 auth_version（写入 ver）
     * @return 紧凑 JWT 字符串
     */
    public String generateToken(Long userId, String jti, int authVersion) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expireSeconds * 1000);
        return Jwts.builder()
                .setSubject(String.valueOf(userId))
                .setId(jti)
                .claim("ver", authVersion)
                .setIssuedAt(now)
                .setExpiration(expiry)
                .signWith(secretKey, SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * 解析并验签令牌；签名错误、过期等抛 JwtException 由调用方处理。
     */
    public Claims parseToken(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(secretKey)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /** 生成随机 jti */
    public String newJti() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    /** 有效期（秒） */
    public long getExpireSeconds() {
        return expireSeconds;
    }

    /** Redis 登录键完整格式 */
    public String authTokenKey(String jti) {
        return Constants.REDIS_AUTH_TOKEN_PREFIX + jti;
    }
}
