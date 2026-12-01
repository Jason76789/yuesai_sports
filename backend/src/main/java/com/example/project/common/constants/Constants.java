package com.example.project.common.constants;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 全局常量：Redis 键格式、TTL、有效报名状态等。
 */
public final class Constants {

    private Constants() {
    }

    /** Redis 登录键前缀：auth:token:{jti} -> userId */
    public static final String REDIS_AUTH_TOKEN_PREFIX = "auth:token:";

    /** 统计缓存键：meet:{id}:registration-stats */
    public static final String REDIS_MEET_STATS_PREFIX = "meet:";
    public static final String REDIS_MEET_STATS_SUFFIX = ":registration-stats";

    /** JWT / 登录键固定有效期（秒） */
    public static final long AUTH_EXPIRE_SECONDS = 7200L;

    /** JWT 签名算法 */
    public static final String JWT_SIGNATURE_ALGORITHM = "HS256";

    /** 有效报名状态：计入名额、兼项与冲突校验的三种状态 */
    public static final List<String> VALID_REGISTRATION_STATUSES =
            List.of("PENDING_LEADER", "PENDING_ADMIN", "APPROVED");

    /** 待初审状态 */
    public static final String REG_STATUS_PENDING_LEADER = "PENDING_LEADER";
    /** 待复核状态 */
    public static final String REG_STATUS_PENDING_ADMIN = "PENDING_ADMIN";
    /** 已通过 */
    public static final String REG_STATUS_APPROVED = "APPROVED";
    /** 已驳回 */
    public static final String REG_STATUS_REJECTED = "REJECTED";
    /** 已撤回 */
    public static final String REG_STATUS_WITHDRAWN = "WITHDRAWN";

    /** 管理员重置密码的默认明文（与演示账号初始密码一致） */
    public static final String DEFAULT_RESET_PASSWORD = "123456";

    /** 系统纪元起点：用于赛事时间下界校验 */
    public static final LocalDateTime MIN_DATETIME = LocalDateTime.of(2000, 1, 1, 0, 0, 0);

    /** 分页默认大小 */
    public static final int DEFAULT_PAGE_SIZE = 10;
    /** 分页大小上限 */
    public static final int MAX_PAGE_SIZE = 100;
}
