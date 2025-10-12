package com.yupi.yuaicodemother.ai.tools;

import cn.hutool.core.io.FileUtil;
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
import java.nio.file.StandardOpenOption;

/**
 * 文件写入工具
 * 支持 AI 通过工具调用的方式写入文件
 */
@Slf4j
@Component
public class FileWriteTool extends BaseTool {

    @Autowired
    private ProjectStateManager projectStateManager;
    
    @Autowired
    private CodeValidationTool codeValidationTool;

    @Tool("写入文件到指定路径")
    public String writeFile(
            @P("文件的相对路径")
            String relativeFilePath,
            @P("要写入文件的内容")
            String content,
            @ToolMemoryId Long appId
    ) {
        // 防循环检查：检查是否可以继续生成
        if (!projectStateManager.canContinueGeneration(appId)) {
            return "项目生成已达到限制，停止生成文件。" + projectStateManager.getProjectStats(appId);
        }
        
        // 防循环检查：检查文件是否已经生成过
        if (projectStateManager.isFileAlreadyGenerated(appId, relativeFilePath)) {
            log.warn("文件 {} 已存在于项目 {} 中，跳过重复生成", relativeFilePath, appId);
            return "文件已存在，跳过生成: " + relativeFilePath;
        }
        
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
            // 代码验证和修复
            String validatedContent = codeValidationTool.validateAndFixCode(relativeFilePath, content);
            if (!validatedContent.equals(content)) {
                log.info("已自动修复文件 {} 的代码语法错误", relativeFilePath);
            }
            
            // 创建父目录（如果不存在）
            Path parentDir = path.getParent();
            if (parentDir != null) {
                Files.createDirectories(parentDir);
            }
            // 写入修复后的文件内容
            Files.write(path, validatedContent.getBytes(),
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING);
            log.info("成功写入文件: {}", path.toAbsolutePath());
            
            // 记录文件生成
            projectStateManager.recordFileGeneration(appId, relativeFilePath);
            
            // 注意要返回相对路径，不能让 AI 把文件绝对路径返回给用户
            return "文件写入成功: " + relativeFilePath;
        } catch (IOException e) {
            String errorMessage = "文件写入失败: " + relativeFilePath + ", 错误: " + e.getMessage();
            log.error(errorMessage, e);
            return errorMessage;
        }
    }

    @Override
    public String getToolName() {
        return "writeFile";
    }

    @Override
    public String getDisplayName() {
        return "写入文件";
    }

    @Override
    public StreamMessageTypeEnum getMessageType() {
        return StreamMessageTypeEnum.TOOL_FILE_WRITE;
    }

    @Override
    public String generateToolExecutedResult(JSONObject arguments) {
        String relativeFilePath = arguments.getStr("relativeFilePath");
        String suffix = FileUtil.getSuffix(relativeFilePath);
        String content = arguments.getStr("content");
        return String.format("""
                        [工具调用] %s %s
                        ```%s
                        %s
                        ```
                        """, getDisplayName(), relativeFilePath, suffix, content);
    }

    @Override
    protected void fillMessageData(ToolMessage.ToolMessageData data, JSONObject arguments) {
        String relativeFilePath = arguments.getStr("relativeFilePath");
        String content = arguments.getStr("content");
        data.setFilePath(relativeFilePath);
        data.setStatus("success");
        data.setExtraData(content);
    }
}
