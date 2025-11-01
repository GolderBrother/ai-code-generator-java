package com.yupi.yuaicodemother.exception;

import com.yupi.yuaicodemother.model.dto.common.BaseResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/**
 * Global Exception Handler
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ImageValidationException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public BaseResponse<?> handleImageValidationException(ImageValidationException e) {
        log.error("Image validation error: {}", e.getMessage());
        return BaseResponse.error(e.getErrorCode(), e.getMessage());
    }

    @ExceptionHandler(StorageException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public BaseResponse<?> handleStorageException(StorageException e) {
        log.error("Storage error: {}", e.getMessage(), e);
        return BaseResponse.error(e.getErrorCode(), "File storage failed. Please try again.");
    }

    @ExceptionHandler(AIServiceException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public BaseResponse<?> handleAIServiceException(AIServiceException e) {
        log.error("AI service error: {}", e.getMessage(), e);
        return BaseResponse.error(e.getErrorCode(), e.getMessage());
    }

    @ExceptionHandler(QuotaExceededException.class)
    @ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
    public BaseResponse<?> handleQuotaExceededException(QuotaExceededException e) {
        log.warn("Quota exceeded: {}", e.getMessage());
        return BaseResponse.error(e.getErrorCode(), e.getMessage());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    @ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
    public BaseResponse<?> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException e) {
        log.error("File too large: {}", e.getMessage());
        return BaseResponse.error("FILE_TOO_LARGE", 
            "Image size exceeds 10MB limit. Please compress or resize your image.");
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public BaseResponse<?> handleGenericException(Exception e) {
        log.error("Unexpected error: {}", e.getMessage(), e);
        return BaseResponse.error("INTERNAL_ERROR", "An unexpected error occurred. Please try again later.");
    }
}
