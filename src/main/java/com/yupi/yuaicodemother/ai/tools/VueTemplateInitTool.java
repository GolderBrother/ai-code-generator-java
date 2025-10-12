package com.yupi.yuaicodemother.ai.tools;

import cn.hutool.json.JSONObject;
import com.yupi.yuaicodemother.ai.model.message.StreamMessageTypeEnum;
import com.yupi.yuaicodemother.ai.model.message.ToolMessage;
import com.yupi.yuaicodemother.model.enums.VueTemplateTypeEnum;
import com.yupi.yuaicodemother.service.VueTemplateService;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Vue 模板初始化工具
 * 使用官方CLI创建Vue项目基础模板
 */
@Slf4j
@Component
public class VueTemplateInitTool extends BaseTool {

    @Autowired
    private VueTemplateService vueTemplateService;

    @Autowired
    private ProjectStateManager projectStateManager;

    @Tool("初始化Vue项目模板，使用官方CLI创建基础项目结构")
    public String initVueTemplate(
            @ToolMemoryId Long appId
    ) {
        // 防循环检查
        if (!projectStateManager.canContinueGeneration(appId)) {
            return "项目生成已达到限制，停止初始化模板。" + projectStateManager.getProjectStats(appId);
        }

        try {
            if (projectStateManager.isTemplateInitialized(appId)) {
                log.info("项目 {} 模板已标记初始化，跳过", appId);
                return "Vue项目模板已存在或已初始化标记，跳过初始化。";
            }
            if (vueTemplateService.isTemplateExists(appId)) {
                projectStateManager.setTemplateInitialized(appId, true);
                log.info("项目 {} 模板已存在，设置初始化标记并跳过", appId);
                return "Vue项目模板已存在，跳过初始化。可以直接开始生成业务代码。";
            }

            VueTemplateTypeEnum template = VueTemplateTypeEnum.getDefault();
            log.info("开始为项目 {} 初始化官方最新Vue模板", appId);

            boolean success = vueTemplateService.createVueProjectFromCli(appId, template);
            
            if (success) {
                projectStateManager.recordToolCall(appId);
                projectStateManager.setTemplateInitialized(appId, true);
                String projectPath = vueTemplateService.getProjectPath(appId);
                log.info("Vue项目模板初始化成功: {}", projectPath);
                
                return String.format("""
                        Vue项目模板初始化成功！
                        
                        使用官方最新模板 (TypeScript + Router + Pinia + ESLint)
                        项目路径: %s
                        
                        基础文件已创建完成，现在可以开始生成业务相关的页面和组件。
                        """, "vue_project_" + appId);
            } else {
                return "Vue项目模板初始化失败，请检查系统环境和网络连接。";
            }

        } catch (Exception e) {
            String errorMessage = "初始化Vue模板时发生异常: " + e.getMessage();
            log.error(errorMessage, e);
            return errorMessage;
        }
    }

    @Override
    public String getToolName() {
        return "initVueTemplate";
    }

    @Override
    public String getDisplayName() {
        return "初始化Vue模板";
    }

    @Override
    public StreamMessageTypeEnum getMessageType() {
        return StreamMessageTypeEnum.TOOL_VUE_TEMPLATE_INIT;
    }

    @Override
    public String generateToolExecutedResult(JSONObject arguments) {
        return String.format("[工具调用] %s - 使用官方最新模板", getDisplayName());
    }

    @Override
    protected void fillMessageData(ToolMessage.ToolMessageData data, JSONObject arguments) {
        data.setStatus("success");
        data.setExtraData("使用官方最新模板");
    }
}