package com.yupi.yuaicodemother.ai.tools;

import cn.hutool.core.io.FileUtil;
import cn.hutool.json.JSONObject;
import com.yupi.yuaicodemother.ai.model.message.StreamMessageTypeEnum;
import com.yupi.yuaicodemother.ai.model.message.ToolMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * 代码验证和修复工具
 * 用于验证和修复AI生成的代码中的常见错误
 */
@Slf4j
@Component
public class CodeValidationTool extends BaseTool {
    
    // Vue 单文件组件语法模式
    private static final Pattern VUE_SFC_PATTERN = Pattern.compile("^\\s*<script\\s+setup\\s+lang=\"ts\">", Pattern.MULTILINE);
    
    // TypeScript 文件扩展名
    private static final String TS_EXTENSION = ".ts";
    private static final String VUE_EXTENSION = ".vue";
    
    /**
     * 验证并修复代码内容
     * 
     * @param filePath 文件路径
     * @param content 文件内容
     * @return 修复后的内容
     */
    public String validateAndFixCode(String filePath, String content) {
        try {
            String fixedContent = content;
            
            // 检查 TypeScript 文件是否错误使用了 Vue 单文件组件语法
            if (filePath.endsWith(TS_EXTENSION) && !filePath.endsWith(VUE_EXTENSION)) {
                fixedContent = fixTypeScriptVueSyntaxError(filePath, fixedContent);
            }
            
            // 可以添加更多验证规则...
            
            return fixedContent;
            
        } catch (Exception e) {
            log.error("代码验证失败: {}, 错误: {}", filePath, e.getMessage(), e);
            return content; // 返回原内容，避免破坏
        }
    }
    
    /**
     * 修复 TypeScript 文件中的 Vue 单文件组件语法错误
     */
    private String fixTypeScriptVueSyntaxError(String filePath, String content) {
        if (VUE_SFC_PATTERN.matcher(content).find()) {
            log.warn("检测到 TypeScript 文件 {} 错误使用了 Vue 单文件组件语法，正在修复...", filePath);
            
            // 移除 Vue 单文件组件的标签
            String fixedContent = content
                    .replaceAll("^\\s*<script\\s+setup\\s+lang=\"ts\">\\s*", "") // 移除开始标签
                    .replaceAll("\\s*</script>\\s*$", ""); // 移除结束标签
            
            // 清理多余的空行
            fixedContent = fixedContent.trim() + "\n";
            
            log.info("已修复 TypeScript 文件 {} 的语法错误", filePath);
            return fixedContent;
        }
        
        return content;
    }
    
    /**
     * 检查文件内容是否有常见错误
     */
    public boolean hasCommonErrors(String filePath, String content) {
        // 检查 TypeScript 文件是否使用了 Vue 语法
        if (filePath.endsWith(TS_EXTENSION) && !filePath.endsWith(VUE_EXTENSION)) {
            if (VUE_SFC_PATTERN.matcher(content).find()) {
                return true;
            }
        }
        
        // 检查 Vue 文件是否缺少必要的模板结构
        if (filePath.endsWith(VUE_EXTENSION)) {
            if (!content.contains("<template>") || !content.contains("</template>")) {
                return true;
            }
        }
        
        // 检查路由文件是否有语法错误
        if (filePath.contains("router") && filePath.endsWith(TS_EXTENSION)) {
            if (!content.contains("createRouter") || !content.contains("export default")) {
                return true;
            }
        }
        
        return false;
    }
    
    /**
     * 获取文件验证报告
     */
    public String getValidationReport(String filePath, String content) {
        StringBuilder report = new StringBuilder();
        
        if (filePath.endsWith(TS_EXTENSION) && !filePath.endsWith(VUE_EXTENSION)) {
            if (VUE_SFC_PATTERN.matcher(content).find()) {
                report.append("- TypeScript文件不应使用Vue单文件组件语法\n");
            }
        }
        
        if (filePath.endsWith(VUE_EXTENSION)) {
            if (!content.contains("<template>")) {
                report.append("- Vue文件缺少<template>标签\n");
            }
            if (!content.contains("</template>")) {
                report.append("- Vue文件缺少</template>结束标签\n");
            }
        }
        
        return report.toString();
    }

    @Override
    public String getToolName() {
        return "codeValidation";
    }

    @Override
    public String getDisplayName() {
        return "代码验证";
    }

    @Override
    public StreamMessageTypeEnum getMessageType() {
        return StreamMessageTypeEnum.TOOL_CODE_VALIDATION;
    }

    @Override
    public String generateToolExecutedResult(JSONObject arguments) {
        return String.format("[工具调用] %s 验证代码语法", getDisplayName());
    }

    @Override
    protected void fillMessageData(ToolMessage.ToolMessageData data, JSONObject arguments) {
        data.setStatus("success");
        data.setExtraData("验证代码语法");
    }
}