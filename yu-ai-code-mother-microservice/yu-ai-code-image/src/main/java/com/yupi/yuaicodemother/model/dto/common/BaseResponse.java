package com.yupi.yuaicodemother.model.dto.common;

import lombok.Data;

/**
 * Base Response DTO
 */
@Data
public class BaseResponse<T> {
    
    private boolean success;
    private T data;
    private String errorCode;
    private String message;
    private String timestamp;
    
    public static <T> BaseResponse<T> success(T data) {
        BaseResponse<T> response = new BaseResponse<>();
        response.setSuccess(true);
        response.setData(data);
        response.setTimestamp(java.time.Instant.now().toString());
        return response;
    }
    
    public static <T> BaseResponse<T> error(String errorCode, String message) {
        BaseResponse<T> response = new BaseResponse<>();
        response.setSuccess(false);
        response.setErrorCode(errorCode);
        response.setMessage(message);
        response.setTimestamp(java.time.Instant.now().toString());
        return response;
    }
}
