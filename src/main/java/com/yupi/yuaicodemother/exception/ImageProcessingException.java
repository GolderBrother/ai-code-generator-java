package com.yupi.yuaicodemother.exception;

/**
 * 图片处理异常
 * 用于图片上传、分析等操作失败时抛出
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
public class ImageProcessingException extends RuntimeException {

    private final ErrorCode errorCode;

    /**
     * 构造函数
     *
     * @param errorCode 错误码
     * @param message   错误信息
     */
    public ImageProcessingException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    /**
     * 构造函数
     *
     * @param errorCode 错误码
     * @param message   错误信息
     * @param cause     原因异常
     */
    public ImageProcessingException(ErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    /**
     * 获取错误码
     */
    public ErrorCode getErrorCode() {
        return errorCode;
    }

    /**
     * 创建图片上传失败异常
     */
    public static ImageProcessingException uploadFailed(String message) {
        return new ImageProcessingException(ErrorCode.OPERATION_ERROR, "图片上传失败: " + message);
    }

    /**
     * 创建图片上传失败异常(带原因)
     */
    public static ImageProcessingException uploadFailed(String message, Throwable cause) {
        return new ImageProcessingException(ErrorCode.OPERATION_ERROR, "图片上传失败: " + message, cause);
    }

    /**
     * 创建图片分析失败异常
     */
    public static ImageProcessingException analysisFailed(String message) {
        return new ImageProcessingException(ErrorCode.OPERATION_ERROR, "图片分析失败: " + message);
    }

    /**
     * 创建图片分析失败异常(带原因)
     */
    public static ImageProcessingException analysisFailed(String message, Throwable cause) {
        return new ImageProcessingException(ErrorCode.OPERATION_ERROR, "图片分析失败: " + message, cause);
    }

    /**
     * 创建图片分析超时异常
     */
    public static ImageProcessingException analysisTimeout() {
        return new ImageProcessingException(ErrorCode.OPERATION_ERROR, "图片分析超时,请稍后重试");
    }

    /**
     * 创建无效图片URL异常
     */
    public static ImageProcessingException invalidUrl(String url) {
        return new ImageProcessingException(ErrorCode.PARAMS_ERROR, "无效的图片URL: " + url);
    }

    /**
     * 创建图片不存在异常
     */
    public static ImageProcessingException notFound(Long imageId) {
        return new ImageProcessingException(ErrorCode.NOT_FOUND_ERROR, "图片不存在: " + imageId);
    }

    /**
     * 创建图片下载失败异常
     */
    public static ImageProcessingException downloadFailed(String url, Throwable cause) {
        return new ImageProcessingException(ErrorCode.OPERATION_ERROR, 
            "图片下载失败，请检查网络连接或重新上传: " + url, cause);
    }
}
