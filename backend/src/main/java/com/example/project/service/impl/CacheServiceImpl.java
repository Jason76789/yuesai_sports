package com.example.project.service.impl;

import com.example.project.common.constants.Constants;
import com.example.project.service.CacheService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 统计缓存实现：仅用于展示人数，事务提交后失效；任何 Redis 异常仅告警，不影响主流程。
 */
@Slf4j
@Service
public class CacheServiceImpl implements CacheService {

    private static final Duration STATS_TTL = Duration.ofSeconds(30);

    private final StringRedisTemplate stringRedisTemplate;

    public CacheServiceImpl(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Override
    public String getStats(Long meetId) {
        try {
            return stringRedisTemplate.opsForValue().get(statsKey(meetId));
        } catch (Exception e) {
            log.warn("读取统计缓存失败（回源 MySQL）: meetId={}", meetId, e);
            return null;
        }
    }

    @Override
    public void putStats(Long meetId, String json) {
        try {
            ValueOperations<String, String> ops = stringRedisTemplate.opsForValue();
            ops.set(statsKey(meetId), json, STATS_TTL);
        } catch (Exception e) {
            log.warn("写入统计缓存失败（不影响主流程）: meetId={}", meetId, e);
        }
    }

    @Override
    public void evictStats(Long meetId) {
        try {
            stringRedisTemplate.delete(statsKey(meetId));
        } catch (Exception e) {
            log.warn("失效统计缓存失败（仅告警）: meetId={}", meetId, e);
        }
    }

    private String statsKey(Long meetId) {
        return Constants.REDIS_MEET_STATS_PREFIX + meetId + Constants.REDIS_MEET_STATS_SUFFIX;
    }
}
