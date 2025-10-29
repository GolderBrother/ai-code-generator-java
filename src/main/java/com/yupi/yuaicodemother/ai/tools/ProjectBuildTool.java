package com.yupi.yuaicodemother.ai.tools;

import cn.hutool.json.JSONObject;
import com.yupi.yuaicodemother.ai.model.message.StreamMessageTypeEnum;
import com.yupi.yuaicodemother.ai.model.message.ToolMessage;
import com.yupi.yuaicodemother.service.VueTemplateService;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 项目构建工具
 * 调用现有的VueProjectBuilder进行项目构建
 */
@Slf4j
@Component
public class ProjectBuildTool extends BaseTool {

    @Autowired
    private VueTemplateService vueTemplateService;

    @Autowired
    private ProjectStateManager projectStateManager;

    @Tool("构建Vue项目，生成dist目录用于部署")
    public String buildVueProject(
            @ToolMemoryId Long appId
    ) {
        // 防循环检查
        if (!projectStateManager.canContinueGeneration(appId)) {
            return "项目生成已达到限制，停止构建项目。" + projectStateManager.getProjectStats(appId);
        }

        try {
            // 检查项目是否存在
            if (!vueTemplateService.isTemplateExists(appId)) {
                return "错误：Vue项目模板尚未初始化，请先调用【初始化Vue模板】工具";
            }

            log.info("开始构建项目 {}", appId);

            // 使用现有的构建服务
            boolean success = vueTemplateService.buildVueProject(appId);
            
            if (success) {
                // 记录工具调用
                projectStateManager.recordToolCall(appId);
                
                String projectPath = vueTemplateService.getProjectPath(appId);
                log.info("Vue项目构建成功: {}", projectPath);
                
                return String.format("""
                        Vue项目构建成功！
                        
                        项目路径: %s
                        dist目录已生成，可以进行部署或预览。
                        
                        构建已完成，网页应该可以正常显示了。
                        """, "vue_project_" + appId);
            } else {
                return "Vue项目构建失败，请检查代码是否有语法错误或依赖是否正确安装。";
            }

        } catch (Exception e) {
            String errorMessage = "构建Vue项目时发生异常: " + e.getMessage();
            log.error(errorMessage, e);
            return errorMessage;
        }
    }

    @Override
    public String getToolName() {
        return "buildVueProject";
    }

    @Override
    public String getDisplayName() {
        return "构建Vue项目";
    }

    @Override
    public StreamMessageTypeEnum getMessageType() {
        return StreamMessageTypeEnum.TOOL_PROJECT_BUILD;
    }

    @Override
    public String generateToolExecutedResult(JSONObject arguments) {
        return String.format("[工具调用] %s - 生成dist目录", getDisplayName());
    }

    @Override
    protected void fillMessageData(ToolMessage.ToolMessageData data, JSONObject arguments) {
        data.setStatus("success");
        data.setExtraData("生成dist目录");
    }
}