package com.yupi.yuaicodemother.service;

/**
 * 验证码服务接口
 */
public interface VerificationCodeService {
    
    /**
     * 生成验证码
     * @return 6位数字验证码
     */
    String generateCode();
    
    /**
     * 存储验证码到Redis
     * @param email 邮箱地址
     * @param code 验证码
     * @param expireMinutes 过期时间（分钟）
     */
    void storeCode(String email, String code, int expireMinutes);
    
    /**
     * 验证验证码
     * @param email 邮箱地址
     * @param code 验证码
     * @return 是否验证成功
     */
    boolean verifyCode(String email, String code);
    
    /**
     * 删除验证码
     * @param email 邮箱地址
     */
    void deleteCode(String email);
}
