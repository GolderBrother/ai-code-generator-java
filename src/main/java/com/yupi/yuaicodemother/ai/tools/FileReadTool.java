package com.yupi.yuaicodemother.ai.tools;

import cn.hutool.json.JSONObject;
import com.yupi.yuaicodemother.ai.model.message.StreamMessageTypeEnum;
import com.yupi.yuaicodemother.ai.model.message.ToolMessage;
import com.yupi.yuaicodemother.constant.AppConstant;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 文件读取工具
 * 支持 AI 通过工具调用的方式读取文件内容
 */
@Slf4j
@Component
public class FileReadTool extends BaseTool {

    @Autowired
    private ProjectStateManager projectStateManager;

    @Tool("读取指定路径的文件内容")
    public String readFile(
            @P("文件的相对路径")
            String relativeFilePath,
            @ToolMemoryId Long appId
    ) {
        try {
            Path path = Paths.get(relativeFilePath);
            if (!path.isAbsolute()) {
                String projectDirName = "vue_project_" + appId;
                
                // 检查路径是否已经包含项目目录名（避免重复嵌套）
                if (relativeFilePath.startsWith(projectDirName + "/")) {
                    // 路径已包含项目目录，直接基于CODE_OUTPUT_ROOT_DIR解析
                    path = Paths.get(AppConstant.CODE_OUTPUT_ROOT_DIR).resolve(relativeFilePath);
                } else {
                    // 路径不包含项目目录，添加项目根目录前缀
                    Path cliProjectRoot = Paths.get(AppConstant.CODE_OUTPUT_ROOT_DIR, projectDirName);
                    
                    // 检查CLI项目是否存在
                    if (!Files.exists(cliProjectRoot) || !Files.isDirectory(cliProjectRoot)) {
                        return "错误：Vue项目模板尚未初始化，请先调用【初始化Vue模板】工具";
                    }
                    
                    path = cliProjectRoot.resolve(relativeFilePath);
                }
            }
            if (!Files.exists(path) || !Files.isRegularFile(path)) {
                return "错误：文件不存在或不是文件 - " + relativeFilePath;
            }
            
            // 记录工具调用
            projectStateManager.recordToolCall(appId);
            
            return Files.readString(path);
        } catch (IOException e) {
            String errorMessage = "读取文件失败: " + relativeFilePath + ", 错误: " + e.getMessage();
            log.error(errorMessage, e);
            return errorMessage;
        }
    }

    @Override
    public String getToolName() {
        return "readFile";
    }

    @Override
    public String getDisplayName() {
        return "读取文件";
    }

    @Override
    public StreamMessageTypeEnum getMessageType() {
        return StreamMessageTypeEnum.TOOL_FILE_READ;
    }

    @Override
    public String generateToolExecutedResult(JSONObject arguments) {
        String relativeFilePath = arguments.getStr("relativeFilePath");
        return String.format("[工具调用] %s %s", getDisplayName(), relativeFilePath);
    }

    @Override
    protected void fillMessageData(ToolMessage.ToolMessageData data, JSONObject arguments) {
        String relativeFilePath = arguments.getStr("relativeFilePath");
        data.setFilePath(relativeFilePath);
        data.setStatus("success");
    }
} 