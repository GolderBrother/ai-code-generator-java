package com.yupi.yuaicodemother.ai.model.message;

import lombok.Getter;

/**
 * 流式消息类型枚举
 */
@Getter
public enum StreamMessageTypeEnum {

    AI_RESPONSE("ai_response", "AI响应"),
    TOOL_REQUEST("tool_request", "工具请求"),
    TOOL_EXECUTED("tool_executed", "工具执行结果"),
    
    TOOL_FILE_READ("tool_file_read", "文件读取"),
    TOOL_FILE_WRITE("tool_file_write", "文件写入"),
    TOOL_FILE_MODIFY("tool_file_modify", "文件修改"),
    TOOL_FILE_DELETE("tool_file_delete", "文件删除"),
    TOOL_FILE_DIR_READ("tool_file_dir_read", "目录读取"),
    TOOL_PROJECT_BUILD("tool_project_build", "项目构建"),
    TOOL_PROJECT_COMPLETE("tool_project_complete", "项目完成"),
    TOOL_CODE_VALIDATION("tool_code_validation", "代码验证"),
    TOOL_COMPONENT_LIBRARY_INSTALL("tool_component_library_install", "组件库安装"),
    TOOL_VUE_TEMPLATE_INIT("tool_vue_template_init", "Vue模板初始化"),
    TOOL_EXIT("tool_exit", "退出");

    private final String value;
    private final String text;

    StreamMessageTypeEnum(String value, String text) {
        this.value = value;
        this.text = text;
    }

    /**
     * 根据值获取枚举
     */
    public static StreamMessageTypeEnum getEnumByValue(String value) {
        for (StreamMessageTypeEnum typeEnum : values()) {
            if (typeEnum.getValue().equals(value)) {
                return typeEnum;
            }
        }
        return null;
    }
}