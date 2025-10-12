package com.yupi.yuaicodemother.ai.model.message;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 工具消息
 * 用于前端展示工具调用信息
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class ToolMessage extends StreamMessage {
    
    private ToolMessageData data;
    
    @Data
    public static class ToolMessageData {
        private String toolName;
        private String displayName;
        private String filePath;
        private String status;
        private String message;
        private Object extraData;
    }
    
    public static ToolMessage create(StreamMessageTypeEnum type, ToolMessageData data) {
        ToolMessage message = new ToolMessage();
        message.setType(type.getValue());
        message.setData(data);
        return message;
    }
}
