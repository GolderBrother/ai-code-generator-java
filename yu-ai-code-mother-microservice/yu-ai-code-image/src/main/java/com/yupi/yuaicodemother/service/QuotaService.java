package com.yupi.yuaicodemother.service;

import com.yupi.yuaicodemother.exception.QuotaExceededException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;

/**
 * Quota Service for rate limiting
 */
@Slf4j
@Service
public class QuotaService {

    private final RedisTemplate<String, String> redisTemplate;

    @Value("${rate.limit.daily.generations:100}")
    private int dailyLimit;

    public QuotaService(RedisTemplate<String, String> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /**
     * Check and increment quota
     * @throws QuotaExceededException if quota exceeded
     */
    public void checkAndIncrementQuota(Long userId) {
        String key = getQuotaKey(userId);
        String countStr = redisTemplate.opsForValue().get(key);
        int currentCount = countStr != null ? Integer.parseInt(countStr) : 0;

        if (currentCount >= dailyLimit) {
            throw new QuotaExceededException(dailyLimit, currentCount);
        }

        // Increment and set expiration to end of day
        redisTemplate.opsForValue().increment(key);
        redisTemplate.expire(key, Duration.ofHours(24));
        
        log.info("User {} quota: {}/{}", userId, currentCount + 1, dailyLimit);
    }

    /**
     * Get current usage
     */
    public int getCurrentUsage(Long userId) {
        String key = getQuotaKey(userId);
        String countStr = redisTemplate.opsForValue().get(key);
        return countStr != null ? Integer.parseInt(countStr) : 0;
    }

    /**
     * Get remaining quota
     */
    public int getRemainingQuota(Long userId) {
        return dailyLimit - getCurrentUsage(userId);
    }

    private String getQuotaKey(Long userId) {
        return "quota:daily:" + LocalDate.now() + ":user:" + userId;
    }
}
