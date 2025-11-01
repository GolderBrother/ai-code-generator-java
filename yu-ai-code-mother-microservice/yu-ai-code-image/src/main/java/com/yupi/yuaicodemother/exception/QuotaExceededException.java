package com.yupi.yuaicodemother.exception;

/**
 * Quota Exceeded Exception
 */
public class QuotaExceededException extends RuntimeException {
    
    private final String errorCode;
    private final int dailyLimit;
    private final int currentUsage;
    
    public QuotaExceededException(int dailyLimit, int currentUsage) {
        super(String.format("Daily quota exceeded. Limit: %d, Current usage: %d", dailyLimit, currentUsage));
        this.errorCode = "QUOTA_EXCEEDED";
        this.dailyLimit = dailyLimit;
        this.currentUsage = currentUsage;
    }
    
    public String getErrorCode() {
        return errorCode;
    }
    
    public int getDailyLimit() {
        return dailyLimit;
    }
    
    public int getCurrentUsage() {
        return currentUsage;
    }
}
