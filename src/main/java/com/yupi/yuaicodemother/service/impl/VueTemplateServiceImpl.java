package com.yupi.yuaicodemother.service.impl;

import cn.hutool.core.util.RuntimeUtil;
import com.yupi.yuaicodemother.constant.AppConstant;
import com.yupi.yuaicodemother.core.builder.VueProjectBuilder;
import com.yupi.yuaicodemother.model.enums.VueTemplateTypeEnum;
import com.yupi.yuaicodemother.service.VueTemplateService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Vue 模板服务实现
 */
@Slf4j
@Service
public class VueTemplateServiceImpl implements VueTemplateService {

    @Override
    public boolean createVueProjectFromCli(Long appId, VueTemplateTypeEnum templateType) {
        String projectPath = getProjectPath(appId);
        
        // 如果项目已存在，先删除
        try {
            Path projectDir = Paths.get(projectPath);
            if (Files.exists(projectDir)) {
                deleteDirectory(projectDir.toFile());
            }
        } catch (Exception e) {
            log.warn("删除已有项目目录失败: {}", e.getMessage());
        }

        // 创建父目录
        File parentDir = new File(projectPath).getParentFile();
        if (!parentDir.exists()) {
            parentDir.mkdirs();
        }

        // 使用 npm create vue@latest 创建项目，始终使用官方最新模板
        return createProjectWithVueCli(appId);
    }

    @Override
    public boolean isTemplateExists(Long appId) {
        String projectPath = getProjectPath(appId);
        File projectDir = new File(projectPath);
        
        // 检查项目目录是否存在且包含 package.json
        if (!projectDir.exists() || !projectDir.isDirectory()) {
            return false;
        }
        
        File packageJson = new File(projectDir, "package.json");
        return packageJson.exists();
    }

    @Override
    public String getProjectPath(Long appId) {
        String projectDirName = "vue_project_" + appId;
        return Paths.get(AppConstant.CODE_OUTPUT_ROOT_DIR, projectDirName).toString();
    }

    /**
     * 使用 Vue CLI 创建项目 - 直接使用 Vite 模板（更简单可靠）
     */
    private boolean createProjectWithVueCli(Long appId) {
        // 直接使用 Vite 的 Vue-TS 模板，更简单可靠
        return createProjectWithVite(appId, VueTemplateTypeEnum.getDefault());
    }

    /**
     * 使用 Vite 模板创建项目 - 非交互式，支持TypeScript
     */
    private boolean createProjectWithVite(Long appId, VueTemplateTypeEnum templateType) {
        try {
            String finalProjectName = "vue_project_" + appId;
            String tempProjectName = "temp_vue_" + appId;  // 使用临时名称避免嵌套
            String parentPath = AppConstant.CODE_OUTPUT_ROOT_DIR;
            
            // 构建命令：npm create vite@latest project_name -- --template vue-ts
            List<String> command = List.of(
                getNpmCommand(),
                "create",
                "vite@latest",
                tempProjectName,
                "--",
                "--template",
                "vue-ts"  // 直接使用 vue-ts 模板
            );
            
            log.info("执行Vite命令: {} 在目录: {}", String.join(" ", command), parentPath);
            
            ProcessBuilder processBuilder = new ProcessBuilder(command);
            processBuilder.directory(new File(parentPath));
            processBuilder.redirectErrorStream(true);
            
            Process process = processBuilder.start();
            
            // 读取输出
            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                }
            }
            
            // 等待完成
            boolean finished = process.waitFor(3, TimeUnit.MINUTES);
            if (!finished) {
                log.error("Vite创建项目超时");
                process.destroyForcibly();
                return false;
            }
            
            int exitCode = process.exitValue();
            if (exitCode == 0) {
                log.info("Vite项目创建成功: {}", tempProjectName);
                
                // 重命名为最终项目名称
                File tempDir = new File(parentPath, tempProjectName);
                File finalDir = new File(parentPath, finalProjectName);
                
                // 如果最终目录已存在，先删除
                if (finalDir.exists()) {
                    deleteDirectory(finalDir);
                }
                
                boolean renamed = tempDir.renameTo(finalDir);
                if (!renamed) {
                    log.error("重命名项目目录失败: {} -> {}", tempProjectName, finalProjectName);
                    return false;
                }
                
                log.info("项目目录重命名成功: {} -> {}", tempProjectName, finalProjectName);
                
                // 后处理：安装依赖和创建基础结构
                return postProcessProject(finalProjectName, parentPath);
            } else {
                log.error("Vite创建项目失败，退出码: {}, 输出: {}", exitCode, output.toString());
                return false;
            }
            
        } catch (Exception e) {
            log.error("使用Vite创建项目时发生异常", e);
            return false;
        }
    }

    /**
     * 获取npm命令
     */
    private String getNpmCommand() {
        // 为避免 Node 版本不满足导致 Vite 构建失败，允许通过环境变量 NODE_BIN 指定符合要求的 Node/npm 可执行路径
        String nodeBin = System.getenv("NODE_BIN");
        if (nodeBin != null && !nodeBin.isBlank()) {
            File npmPath = new File(nodeBin, isWindows() ? "npm.cmd" : "npm");
            if (npmPath.exists() && npmPath.canExecute()) {
                return npmPath.getAbsolutePath();
            }
        }
        // 未指定时走系统默认 npm
        if (isWindows()) {
            return "npm.cmd";
        }
        return "npm";
    }

    /**
     * 检查是否为Windows系统
     */
    private boolean isWindows() {
        return System.getProperty("os.name").toLowerCase().contains("windows");
    }

    /**
     * 后处理项目：安装依赖和创建基础结构
     */
    private boolean postProcessProject(String projectName, String parentPath) {
        try {
            File projectDir = new File(parentPath, projectName);
            
            // 1. 修改package.json，简化build命令（跳过类型检查）
            updatePackageJson(projectDir);
            
            // 2. 安装 vue-router 和 pinia
            boolean installSuccess = installDependencies(projectDir);
            
            // 3. 创建基础目录结构
            createBasicDirectories(projectDir);
            
            // 4. 更新App.vue以支持路由
            updateAppFile(projectDir);
            
            // 5. 更新main.ts以支持router和pinia
            updateMainFile(projectDir);
            
            // 6. 更新vite.config.ts以支持路径别名
            updateViteConfig(projectDir);
            
            log.info("项目后处理完成: {}", projectName);
            return installSuccess; // 返回安装结果
            
        } catch (Exception e) {
            log.error("后处理项目时发生异常", e);
            return true; // 基础项目已创建成功
        }
    }

    /**
     * 安装依赖 - 只安装基础依赖，让AI自主选择UI组件库
     */
    private boolean installDependencies(File projectDir) {
        try {
            List<String> installCommand = List.of(
                getNpmCommand(),
                "install",
                "vue-router@4",
                "pinia",
                "@vueuse/core",
                "lodash-es"
            );
            
            log.info("安装必需依赖: {} 在目录: {}", String.join(" ", installCommand), projectDir.getAbsolutePath());
            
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
                log.error("NPM安装超时");
                process.destroyForcibly();
                return false;
            }
            
            int exitCode = process.exitValue();
            if (exitCode == 0) {
                log.info("依赖安装成功");
                return true;
            } else {
                log.warn("依赖安装失败: {}", output.toString());
                return false;
            }
            
        } catch (Exception e) {
            log.error("安装依赖时发生异常", e);
            return false;
        }
    }

    /**
     * 创建基础目录结构
     */
    private void createBasicDirectories(File projectDir) {
        try {
            // 创建必要的目录
            new File(projectDir, "src/components").mkdirs();
            new File(projectDir, "src/pages").mkdirs();  
            new File(projectDir, "src/router").mkdirs();
            new File(projectDir, "src/stores").mkdirs();
            new File(projectDir, "src/utils").mkdirs();
            
            log.info("基础目录结构创建完成");
        } catch (Exception e) {
            log.error("创建目录结构失败", e);
        }
    }

    /**
     * 更新App.vue文件，配置路由视图
     */
    private void updateAppFile(File projectDir) {
        try {
            File appFile = new File(projectDir, "src/App.vue");
            if (appFile.exists()) {
                // 创建支持路由的App.vue内容 - 简洁的布局模板
                String appContent = """
                    <template>
                      <div id="app" class="min-h-screen flex flex-col">
                        <!-- 导航栏 -->
                        <header class="bg-white shadow-md py-4 px-6">
                          <div class="container mx-auto flex justify-between items-center">
                            <h1 class="text-2xl font-bold text-gray-800">网站标题</h1>
                            <nav class="space-x-4">
                              <router-link to="/" class="text-gray-700 hover:text-blue-600">首页</router-link>
                              <router-link to="/about" class="text-gray-700 hover:text-blue-600">关于我们</router-link>
                            </nav>
                          </div>
                        </header>
                    
                        <!-- 主内容区域 - 显示路由页面 -->
                        <main class="flex-grow container mx-auto px-6 py-12">
                          <router-view />
                        </main>
                    
                        <!-- 页脚 -->
                        <footer class="bg-gray-100 py-6 px-6">
                          <div class="container mx-auto text-center text-gray-600">
                            <p>&copy; {{ currentYear }} 网站标题. 保留所有权利.</p>
                          </div>
                        </footer>
                      </div>
                    </template>
                    
                    <script setup lang="ts">
                    import { ref, onMounted } from 'vue'
                    
                    const currentYear = ref(new Date().getFullYear())
                    </script>
                    
                    <style>
                    #app {
                      font-family: Avenir, Helvetica, Arial, sans-serif;
                      -webkit-font-smoothing: antialiased;
                      -moz-osx-font-smoothing: grayscale;
                    }
                    </style>
                    """;
                
                Files.writeString(appFile.toPath(), appContent);
                log.info("App.vue文件更新完成，已配置布局和router-view");
            }
        } catch (Exception e) {
            log.error("更新App.vue文件失败", e);
        }
    }

    /**
     * 更新main.ts文件
     */
    private void updateMainFile(File projectDir) {
        try {
            File mainFile = new File(projectDir, "src/main.ts");
            if (mainFile.exists()) {
                // 创建支持router、pinia的基础main.ts内容，让AI自主选择UI组件库
                String mainContent = """
                    import { createApp } from 'vue'
                    import { createPinia } from 'pinia'
                    import router from './router'
                    import './style.css'
                    import App from './App.vue'
                    
                    const app = createApp(App)
                    app.use(createPinia())
                    app.use(router)
                    app.mount('#app')
                    """;
                
                Files.writeString(mainFile.toPath(), mainContent);
                log.info("main.ts文件更新完成");
            }
        } catch (Exception e) {
            log.error("更新main.ts文件失败", e);
        }
    }

    /**
     * 更新package.json文件，简化build命令
     */
    private void updatePackageJson(File projectDir) {
        try {
            File packageJsonFile = new File(projectDir, "package.json");
            if (packageJsonFile.exists()) {
                String content = Files.readString(packageJsonFile.toPath());
                // 将 "vue-tsc -b && vite build" 替换为 "vite build"
                content = content.replace("\"vue-tsc -b && vite build\"", "\"vite build\"");
                Files.writeString(packageJsonFile.toPath(), content);
                log.info("package.json构建命令已简化，跳过类型检查");
            }
        } catch (Exception e) {
            log.error("更新package.json失败", e);
        }
    }

    /**
     * 更新vite.config.ts文件
     */
    private void updateViteConfig(File projectDir) {
        try {
            File viteConfigFile = new File(projectDir, "vite.config.ts");
            if (viteConfigFile.exists()) {
                String viteConfigContent = """
                    import { defineConfig } from 'vite'
                    import vue from '@vitejs/plugin-vue'
                    import { fileURLToPath, URL } from 'node:url'
                    
                    export default defineConfig({
                      base: './',
                      plugins: [vue()],
                      resolve: {
                        alias: {
                          '@': fileURLToPath(new URL('./src', import.meta.url))
                        }
                      }
                    })
                    """;
                
                Files.writeString(viteConfigFile.toPath(), viteConfigContent);
                log.info("vite.config.ts文件更新完成");
            }
        } catch (Exception e) {
            log.error("更新vite.config.ts文件失败", e);
        }
    }

    @Override
    public boolean buildVueProject(Long appId) {
        String projectPath = getProjectPath(appId);
        // 使用现有的VueProjectBuilder
        VueProjectBuilder builder = new VueProjectBuilder();
        return builder.buildProject(projectPath);
    }

    /**
     * 递归删除目录
     */
    private void deleteDirectory(File directory) throws IOException {
        if (directory.exists()) {
            File[] files = directory.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (file.isDirectory()) {
                        deleteDirectory(file);
                    } else {
                        file.delete();
                    }
                }
            }
            directory.delete();
        }
    }
}