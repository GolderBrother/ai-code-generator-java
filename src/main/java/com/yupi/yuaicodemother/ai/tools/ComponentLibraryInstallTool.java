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

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 组件库安装工具
 * 让AI自主选择并安装UI组件库
 */
@Slf4j
@Component
public class ComponentLibraryInstallTool extends BaseTool {

    @Autowired
    private ProjectStateManager projectStateManager;

    @Tool("安装UI组件库，优先推荐Ant Design Vue，支持Element Plus、Naive UI等")
    public String installComponentLibrary(
            @ToolMemoryId Long appId,
            @P("组件库名称，推荐：ant-design-vue，其他：element-plus, naive-ui, quasar") String libraryName
    ) {
        // 防循环检查
        if (!projectStateManager.canContinueGeneration(appId)) {
            return "项目生成已达到限制，停止安装组件库。" + projectStateManager.getProjectStats(appId);
        }

        try {
            String projectPath = AppConstant.CODE_OUTPUT_ROOT_DIR + "/vue_project_" + appId;
            File projectDir = new File(projectPath);
            
            if (!projectDir.exists()) {
                return "项目目录不存在，请先初始化Vue模板。";
            }

            // 验证组件库名称
            if (!isValidLibrary(libraryName)) {
                return "不支持的组件库：" + libraryName + "。推荐：ant-design-vue，其他：element-plus, naive-ui, quasar";
            }

            // 安装组件库
            boolean success = installLibrary(projectDir, libraryName);
            
            if (success) {
                projectStateManager.recordToolCall(appId);
                return String.format("✅ 成功安装组件库：%s\n\n现在可以在项目中使用该组件库的组件了。", libraryName);
            } else {
                return String.format("❌ 安装组件库失败：%s\n请检查网络连接或组件库名称。", libraryName);
            }

        } catch (Exception e) {
            String errorMessage = "安装组件库时发生异常: " + e.getMessage();
            log.error(errorMessage, e);
            return errorMessage;
        }
    }

    /**
     * 验证组件库名称
     */
    private boolean isValidLibrary(String libraryName) {
        List<String> validLibraries = List.of(
            "ant-design-vue",  // 优先推荐
            "element-plus",
            "naive-ui",
            "quasar",
            "@quasar/extras",
            "vuetify",
            "primevue"
        );
        return validLibraries.contains(libraryName.toLowerCase());
    }

    /**
     * 安装组件库
     */
    private boolean installLibrary(File projectDir, String libraryName) {
        try {
            String npmCommand = isWindows() ? "npm.cmd" : "npm";
            List<String> installCommand = List.of(
                npmCommand,
                "install",
                libraryName
            );
            
            log.info("安装组件库: {} 在目录: {}", String.join(" ", installCommand), projectDir.getAbsolutePath());
            
            ProcessBuilder processBuilder = new ProcessBuilder(installCommand);
            processBuilder.directory(projectDir);
            processBuilder.redirectErrorStream(true);
            
            Process process = processBuilder.start();
            
            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                    log.debug("NPM安装输出: {}", line);
                }
            }
            
            boolean finished = process.waitFor(2, TimeUnit.MINUTES);
            if (!finished) {
                log.error("组件库安装超时");
                process.destroyForcibly();
                return false;
            }
            
            int exitCode = process.exitValue();
            if (exitCode == 0) {
                log.info("组件库 {} 安装成功", libraryName);
                return true;
            } else {
                log.warn("组件库 {} 安装失败: {}", libraryName, output.toString());
                return false;
            }
            
        } catch (Exception e) {
            log.error("安装组件库时发生异常", e);
            return false;
        }
    }

    /**
     * 检查是否为Windows系统
     */
    private boolean isWindows() {
        return System.getProperty("os.name").toLowerCase().contains("windows");
    }

    @Override
    public String getToolName() {
        return "installComponentLibrary";
    }

    @Override
    public String getDisplayName() {
        return "安装组件库";
    }

    @Override
    public String generateToolRequestResponse() {
        return "[选择工具] 安装组件库";
    }

    @Override
    public StreamMessageTypeEnum getMessageType() {
        return StreamMessageTypeEnum.TOOL_COMPONENT_LIBRARY_INSTALL;
    }

    @Override
    public String generateToolExecutedResult(JSONObject arguments) {
        String libraryName = arguments.getStr("libraryName", "未知组件库");
        return String.format("[工具调用] %s - 安装 %s", getDisplayName(), libraryName);
    }

    @Override
    protected void fillMessageData(ToolMessage.ToolMessageData data, JSONObject arguments) {
        String libraryName = arguments.getStr("libraryName", "未知组件库");
        data.setStatus("success");
        data.setExtraData("安装 " + libraryName);
    }
}
