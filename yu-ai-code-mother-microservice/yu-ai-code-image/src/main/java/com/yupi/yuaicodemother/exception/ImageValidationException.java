package com.yupi.yuaicodemother.exception;

/**
 * Image Validation Exception
 */
public class ImageValidationException extends RuntimeException {
    
    private final String errorCode;
    
    public ImageValidationException(String message) {
        super(message);
        this.errorCode = "IMAGE_VALIDATION_ERROR";
    }
    
    public ImageValidationException(String message, String errorCode) {
        super(message);
        this.errorCode = errorCode;
    }
    
    public String getErrorCode() {
        return errorCode;
    }
}
