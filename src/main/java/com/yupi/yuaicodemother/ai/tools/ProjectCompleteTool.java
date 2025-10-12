package com.yupi.yuaicodemother.ai.tools;

import cn.hutool.json.JSONObject;
import com.yupi.yuaicodemother.ai.model.message.StreamMessageTypeEnum;
import com.yupi.yuaicodemother.ai.model.message.ToolMessage;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 项目完成工具
 * 当项目生成完毕时，AI可以调用此工具标记项目完成
 */
@Slf4j
@Component
public class ProjectCompleteTool extends BaseTool {

    @Autowired
    private ProjectStateManager projectStateManager;

    @Tool("标记项目生成完成")
    public String markProjectComplete(
            @P("项目完成说明")
            String completionMessage,
            @ToolMemoryId Long appId
    ) {
        // 标记项目完成
        projectStateManager.markProjectComplete(appId);
        
        String stats = projectStateManager.getProjectStats(appId);
        log.info("项目 {} 标记为完成: {}", appId, completionMessage);
        
        return String.format("项目生成完成！%s\n\n%s", completionMessage, stats);
    }

    @Override
    public String getToolName() {
        return "markProjectComplete";
    }

    @Override
    public String getDisplayName() {
        return "标记项目完成";
    }

    @Override
    public StreamMessageTypeEnum getMessageType() {
        return StreamMessageTypeEnum.TOOL_PROJECT_COMPLETE;
    }

    @Override
    public String generateToolExecutedResult(JSONObject arguments) {
        String completionMessage = arguments.getStr("completionMessage");
        return String.format("[工具调用] %s: %s", getDisplayName(), completionMessage);
    }

    @Override
    protected void fillMessageData(ToolMessage.ToolMessageData data, JSONObject arguments) {
        String completionMessage = arguments.getStr("completionMessage");
        data.setStatus("success");
        data.setExtraData(completionMessage);
    }
}