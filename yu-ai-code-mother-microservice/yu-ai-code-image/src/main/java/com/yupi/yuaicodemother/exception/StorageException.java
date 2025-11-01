package com.yupi.yuaicodemother.exception;

/**
 * Storage Exception
 */
public class StorageException extends RuntimeException {
    
    private final String errorCode;
    
    public StorageException(String message) {
        super(message);
        this.errorCode = "STORAGE_ERROR";
    }
    
    public StorageException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = "STORAGE_ERROR";
    }
    
    public String getErrorCode() {
        return errorCode;
    }
}
