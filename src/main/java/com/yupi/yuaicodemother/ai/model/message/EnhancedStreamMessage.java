package com.yupi.yuaicodemother.ai.model.message;

import lombok.Data;

/**
 * 增强的流式消息
 * 支持更丰富的消息类型和元数据
 */
@Data
public class EnhancedStreamMessage {
    
    /**
     * 消息类型
     */
    private StreamMessageType type;
    
    /**
     * 消息内容
     */
    private String content;
    
    /**
     * 消息元数据
     */
    private MessageMetadata metadata;
    
    /**
     * 消息类型枚举
     */
    public enum StreamMessageType {
        /**
         * 普通文本内容
         */
        CONTENT,
        
        /**
         * 代码块开始
         */
        CODE_BLOCK_START,
        
        /**
         * 代码块内容
         */
        CODE_BLOCK_CONTENT,
        
        /**
         * 代码块结束
         */
        CODE_BLOCK_END,
        
        /**
         * 进度更新
         */
        PROGRESS,
        
        /**
         * 状态更新
         */
        STATUS,
        
        /**
         * 错误消息
         */
        ERROR,
        
        /**
         * 完成消息
         */
        DONE
    }
    
    /**
     * 消息元数据
     */
    @Data
    public static class MessageMetadata {
        /**
         * 代码块语言
         */
        private String language;
        
        /**
         * 文件名
         */
        private String filename;
        
        /**
         * 进度百分比 (0-100)
         */
        private Integer progress;
        
        /**
         * 状态描述
         */
        private String status;
        
        /**
         * 错误代码
         */
        private String errorCode;
        
        /**
         * 时间戳
         */
        private Long timestamp;
    }
    
    // 静态工厂方法
    public static EnhancedStreamMessage content(String content) {
        EnhancedStreamMessage message = new EnhancedStreamMessage();
        message.setType(StreamMessageType.CONTENT);
        message.setContent(content);
        message.setMetadata(createDefaultMetadata());
        return message;
    }
    
    public static EnhancedStreamMessage codeBlockStart(String language, String filename) {
        EnhancedStreamMessage message = new EnhancedStreamMessage();
        message.setType(StreamMessageType.CODE_BLOCK_START);
        message.setContent("");
        
        MessageMetadata metadata = createDefaultMetadata();
        metadata.setLanguage(language);
        metadata.setFilename(filename);
        message.setMetadata(metadata);
        
        return message;
    }
    
    public static EnhancedStreamMessage codeBlockContent(String content) {
        EnhancedStreamMessage message = new EnhancedStreamMessage();
        message.setType(StreamMessageType.CODE_BLOCK_CONTENT);
        message.setContent(content);
        message.setMetadata(createDefaultMetadata());
        return message;
    }
    
    public static EnhancedStreamMessage codeBlockEnd() {
        EnhancedStreamMessage message = new EnhancedStreamMessage();
        message.setType(StreamMessageType.CODE_BLOCK_END);
        message.setContent("");
        message.setMetadata(createDefaultMetadata());
        return message;
    }
    
    public static EnhancedStreamMessage progress(int progress, String status) {
        EnhancedStreamMessage message = new EnhancedStreamMessage();
        message.setType(StreamMessageType.PROGRESS);
        message.setContent("");
        
        MessageMetadata metadata = createDefaultMetadata();
        metadata.setProgress(progress);
        metadata.setStatus(status);
        message.setMetadata(metadata);
        
        return message;
    }
    
    public static EnhancedStreamMessage status(String status) {
        EnhancedStreamMessage message = new EnhancedStreamMessage();
        message.setType(StreamMessageType.STATUS);
        message.setContent(status);
        
        MessageMetadata metadata = createDefaultMetadata();
        metadata.setStatus(status);
        message.setMetadata(metadata);
        
        return message;
    }
    
    public static EnhancedStreamMessage error(String errorMessage, String errorCode) {
        EnhancedStreamMessage message = new EnhancedStreamMessage();
        message.setType(StreamMessageType.ERROR);
        message.setContent(errorMessage);
        
        MessageMetadata metadata = createDefaultMetadata();
        metadata.setErrorCode(errorCode);
        message.setMetadata(metadata);
        
        return message;
    }
    
    public static EnhancedStreamMessage done() {
        EnhancedStreamMessage message = new EnhancedStreamMessage();
        message.setType(StreamMessageType.DONE);
        message.setContent("");
        message.setMetadata(createDefaultMetadata());
        return message;
    }
    
    private static MessageMetadata createDefaultMetadata() {
        MessageMetadata metadata = new MessageMetadata();
        metadata.setTimestamp(System.currentTimeMillis());
        return metadata;
    }
}