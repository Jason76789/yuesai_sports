package com.example.project.service;

/**
 * 统计缓存服务：仅用于展示（meet:{id}:registration-stats，TTL 30 秒）。
 * 事务提交后失效；失败仅告警不影响主流程；提交判定强制查 MySQL。
 */
public interface CacheService {

    /** 读取统计缓存，未命中或 Redis 异常返回 null */
    String getStats(Long meetId);

    /** 写入统计缓存（TTL 30s），失败仅告警 */
    void putStats(Long meetId, String json);

    /** 失效统计缓存，失败仅告警 */
    void evictStats(Long meetId);
}
