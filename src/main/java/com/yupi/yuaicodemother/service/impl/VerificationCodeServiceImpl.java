package com.yupi.yuaicodemother.service.impl;

import com.yupi.yuaicodemother.service.VerificationCodeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;
import java.util.Random;
import java.util.concurrent.TimeUnit;

/**
 * 验证码服务实现类
 */
@Service
@Slf4j
public class VerificationCodeServiceImpl implements VerificationCodeService {

    @Resource
    private RedisTemplate<String, String> redisTemplate;

    private static final String EMAIL_CODE_PREFIX = "email_code:";
    private static final int CODE_LENGTH = 6;

    @Override
    public String generateCode() {
        Random random = new Random();
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(random.nextInt(10));
        }
        return code.toString();
    }

    @Override
    public void storeCode(String email, String code, int expireMinutes) {
        String key = EMAIL_CODE_PREFIX + email;
        redisTemplate.opsForValue().set(key, code, expireMinutes, TimeUnit.MINUTES);
        log.info("验证码已存储到Redis，邮箱：{}，过期时间：{}分钟", email, expireMinutes);
    }

    @Override
    public boolean verifyCode(String email, String code) {
        String key = EMAIL_CODE_PREFIX + email;
        String storedCode = redisTemplate.opsForValue().get(key);
        
        if (storedCode == null) {
            log.warn("验证码已过期或不存在，邮箱：{}", email);
            return false;
        }
        
        boolean isValid = storedCode.equals(code);
        if (isValid) {
            // 验证成功后删除验证码
            deleteCode(email);
            log.info("验证码验证成功，邮箱：{}", email);
        } else {
            log.warn("验证码验证失败，邮箱：{}", email);
        }
        
        return isValid;
    }

    @Override
    public void deleteCode(String email) {
        String key = EMAIL_CODE_PREFIX + email;
        redisTemplate.delete(key);
        log.info("验证码已删除，邮箱：{}", email);
    }
}
