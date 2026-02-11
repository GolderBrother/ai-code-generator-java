package com.yupi.yuaicodemother.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.yupi.yuaicodemother.ai.AiCodeGenTypeRoutingService;
import com.yupi.yuaicodemother.ai.AiCodeGenTypeRoutingServiceFactory;
import com.yupi.yuaicodemother.ai.guardrail.PromptSafetyInputGuardrail;
import com.yupi.yuaicodemother.constant.AppConstant;
import com.yupi.yuaicodemother.core.AiCodeGeneratorFacade;
import com.yupi.yuaicodemother.core.builder.VueProjectBuilder;
import com.yupi.yuaicodemother.core.handler.StreamHandlerExecutor;
import com.yupi.yuaicodemother.exception.BusinessException;
import com.yupi.yuaicodemother.exception.ErrorCode;
import com.yupi.yuaicodemother.exception.ImageProcessingException;
import com.yupi.yuaicodemother.exception.ThrowUtils;
import com.yupi.yuaicodemother.model.dto.app.AppAddRequest;
import com.yupi.yuaicodemother.model.dto.app.AppQueryRequest;
import com.yupi.yuaicodemother.model.entity.App;
import com.yupi.yuaicodemother.model.entity.AppImage;
import com.yupi.yuaicodemother.mapper.AppMapper;
import com.yupi.yuaicodemother.mapper.AppImageMapper;
import com.yupi.yuaicodemother.model.entity.User;
import static com.yupi.yuaicodemother.model.entity.table.AppImageTableDef.APP_IMAGE;
import com.yupi.yuaicodemother.model.enums.ChatHistoryMessageTypeEnum;
import com.yupi.yuaicodemother.model.enums.CodeGenTypeEnum;
import com.yupi.yuaicodemother.model.vo.AppVO;
import com.yupi.yuaicodemother.model.vo.UserVO;
import com.yupi.yuaicodemother.monitor.MonitorContext;
import com.yupi.yuaicodemother.monitor.MonitorContextHolder;
import com.yupi.yuaicodemother.service.AppService;
import com.yupi.yuaicodemother.service.ChatHistoryService;
import com.yupi.yuaicodemother.service.ImageAnalysisService;
import com.yupi.yuaicodemother.service.ScreenshotService;
import com.yupi.yuaicodemother.service.VersionService;
import com.yupi.yuaicodemother.service.UserService;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.InputGuardrailResult;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.io.File;
import java.io.Serializable;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

/**
 * 应用 服务层实现。
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Service
@Slf4j
public class AppServiceImpl extends ServiceImpl<AppMapper, App> implements AppService {

    @Value("${code.deploy-host:http://localhost}")
    private String deployHost;

    @Resource
    private UserService userService;

    @Resource
    private AiCodeGeneratorFacade aiCodeGeneratorFacade;

    @Resource
    private ChatHistoryService chatHistoryService;

    @Resource
    private StreamHandlerExecutor streamHandlerExecutor;

    @Resource
    private VueProjectBuilder vueProjectBuilder;

    @Resource
    private ScreenshotService screenshotService;

    @Resource
    private AiCodeGenTypeRoutingServiceFactory aiCodeGenTypeRoutingServiceFactory;

    @Resource
    private VersionService versionService;

    @Resource
    private ImageAnalysisService imageAnalysisService;

    @Resource
    private AppImageMapper appImageMapper;

    @Override
    public Flux<String> chatToGenCode(Long appId, String message, User loginUser) {
        // 1. 参数校验
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用 ID 错误");
        ThrowUtils.throwIf(StrUtil.isBlank(message), ErrorCode.PARAMS_ERROR, "提示词不能为空");
        // 2. 查询应用信息
        App app = this.getById(appId);
        ThrowUtils.throwIf(app == null, ErrorCode.NOT_FOUND_ERROR, "应用不存在");
        // 3. 权限校验，仅本人可以和自己的应用对话
        if (!app.getUserId().equals(loginUser.getId())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限访问该应用");
        }
        // 4. 获取应用的代码生成类型
        String codeGenType = app.getCodeGenType();
        CodeGenTypeEnum codeGenTypeEnum = CodeGenTypeEnum.getEnumByValue(codeGenType);
        if (codeGenTypeEnum == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "应用代码生成类型错误");
        }
        // 5. 在调用 AI 前，先保存用户消息到数据库中
        chatHistoryService.addChatMessage(appId, message, ChatHistoryMessageTypeEnum.USER.getValue(), loginUser.getId());
        // 6. 设置监控上下文（用户 ID 和应用 ID）
        MonitorContextHolder.setContext(
                MonitorContext.builder()
                        .userId(loginUser.getId().toString())
                        .appId(appId.toString())
                        .build()
        );
        // 7. 调用 AI 生成代码（流式，支持用户 MCP 工具）
        Flux<String> codeStream = aiCodeGeneratorFacade.generateAndSaveCodeStreamForUser(message, codeGenTypeEnum, appId, loginUser.getId());
        // 8. 收集 AI 响应的内容，并且在完成后保存记录到对话历史
        return streamHandlerExecutor.doExecute(codeStream, chatHistoryService, appId, loginUser, codeGenTypeEnum)
                .doFinally(signalType -> {
                    // 流结束时清理（无论成功/失败/取消）
                    MonitorContextHolder.clearContext();
                });
    }

    @Override
    public Flux<String> chatToGenCodeWithImages(Long appId, String message, List<Long> imageIds, User loginUser) {
        // 1. 参数校验
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用 ID 错误");
        ThrowUtils.throwIf(StrUtil.isBlank(message), ErrorCode.PARAMS_ERROR, "提示词不能为空");
        
        // 2. 查询应用信息
        App app = this.getById(appId);
        ThrowUtils.throwIf(app == null, ErrorCode.NOT_FOUND_ERROR, "应用不存在");
        
        // 3. 权限校验，仅本人可以和自己的应用对话
        if (!app.getUserId().equals(loginUser.getId())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限访问该应用");
        }
        
        // 4. 获取应用的代码生成类型
        String codeGenType = app.getCodeGenType();
        CodeGenTypeEnum codeGenTypeEnum = CodeGenTypeEnum.getEnumByValue(codeGenType);
        if (codeGenTypeEnum == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "应用代码生成类型错误");
        }
        
        // 4.1 验证用户输入（在图片分析之前，使用严格限制）
        if (imageIds != null && !imageIds.isEmpty()) {
            PromptSafetyInputGuardrail userInputGuardrail = 
                new PromptSafetyInputGuardrail(PromptSafetyInputGuardrail.ValidationMode.USER_INPUT);
            
            UserMessage userOnlyMessage = UserMessage.from(message);
            InputGuardrailResult validationResult = userInputGuardrail.validate(userOnlyMessage);
            
            if (validationResult.result() != dev.langchain4j.guardrail.GuardrailResult.Result.SUCCESS) {
                // 从 failures 列表中获取第一个错误消息
                String errorMessage = validationResult.failures().isEmpty() 
                    ? "输入验证失败" 
                    : validationResult.failures().get(0).message();
                    
                log.warn("用户输入未通过安全检查: userId={}, appId={}, messageLength={}, reason={}", 
                         loginUser.getId(), appId, message.length(), errorMessage);
                return Flux.error((Throwable) new BusinessException(ErrorCode.PARAMS_ERROR, errorMessage));
            }
            
            log.info("用户输入验证通过: userId={}, appId={}, messageLength={}, imageCount={}", 
                     loginUser.getId(), appId, message.length(), imageIds.size());
        }
        
        // 5. 使用视觉模型分析图片 (支持超时和错误处理)
        String enhancedMessage = message;
        if (imageIds != null && !imageIds.isEmpty()) {
            try {
                log.info("开始分析 {} 张图片...", imageIds.size());
                
                // 使用 Mono 包装图片分析，支持超时
                String imageAnalysisResult = Mono.fromCallable(() -> {
                            log.info("调用视觉模型分析服务...");
                            return imageAnalysisService.analyzeImages(imageIds);
                        })
                        .timeout(Duration.ofSeconds(120)) // 120秒超时（兜底保护，确保LangChain4j的90秒超时优先触发）
                        .doOnError(TimeoutException.class, e -> {
                            log.error("图片分析超时(120秒)，图片数量: {}", imageIds.size());
                        })
                        .doOnError(ImageProcessingException.class, e -> {
                            log.error("图片处理异常: {}", e.getMessage());
                        })
                        .onErrorResume(TimeoutException.class, e -> {
                            // 超时时转换为 ImageProcessingException
                            return Mono.error(ImageProcessingException.analysisTimeout());
                        })
                        .block(); // 阻塞等待结果
                
                // 将图片分析结果添加到用户消息中
                StringBuilder messageBuilder = new StringBuilder();
                messageBuilder.append(message);
                messageBuilder.append("\n\n");
                messageBuilder.append("=== 图片分析结果 ===\n");
                messageBuilder.append(imageAnalysisResult);
                messageBuilder.append("\n\n");
                messageBuilder.append("请根据以上图片分析结果和用户需求，生成相应的网站代码。");
                messageBuilder.append("确保生成的代码能够还原图片中的设计要素、布局结构和视觉风格。");
                
                enhancedMessage = messageBuilder.toString();
                log.info("图片分析完成，增强后的消息长度: {} 字符 (原始消息: {} 字符, 分析结果: {} 字符, 图片数量: {})", 
                         enhancedMessage.length(), message.length(), imageAnalysisResult.length(), imageIds.size());
                
            } catch (ImageProcessingException e) {
                log.error("图片分析失败: {}", e.getMessage());
                // 抛出异常，让调用方处理并向前端返回错误
                throw e;
            } catch (Exception e) {
                log.error("图片分析失败，未知错误", e);
                // 其他异常也包装为图片处理异常
                throw ImageProcessingException.analysisFailed("未知错误: " + e.getMessage(), e);
            }
        }
        
        // 6. 在调用 AI 前，先保存用户消息到数据库中（保存原始消息，不包含图片分析结果）
        chatHistoryService.addChatMessage(appId, message, ChatHistoryMessageTypeEnum.USER.getValue(), loginUser.getId());
        
        // 7. 设置监控上下文（用户 ID 和应用 ID）
        MonitorContextHolder.setContext(
                MonitorContext.builder()
                        .userId(loginUser.getId().toString())
                        .appId(appId.toString())
                        .build()
        );
        
        // 8. 调用 AI 生成代码（流式），使用增强后的消息
        Flux<String> codeStream = aiCodeGeneratorFacade.generateAndSaveCodeStreamWithImages(enhancedMessage, codeGenTypeEnum, appId, imageIds);
        
        // 8.1 如果有图片分析，先发送状态事件
        if (imageIds != null && !imageIds.isEmpty()) {
            String statusEvent = "event: status\ndata: {\"type\":\"STATUS\",\"content\":\"图片分析完成，开始生成代码...\"}\n\n";
            codeStream = Flux.just(statusEvent).concatWith(codeStream);
        }
        
        // 9. 收集 AI 响应的内容，并且在完成后保存记录到对话历史
        return streamHandlerExecutor.doExecute(codeStream, chatHistoryService, appId, loginUser, codeGenTypeEnum)
                .doFinally(signalType -> {
                    // 流结束时清理（无论成功/失败/取消）
                    MonitorContextHolder.clearContext();
                });
    }

    @Override
    public Long createApp(AppAddRequest appAddRequest, User loginUser) {
        // 参数校验
        String initPrompt = appAddRequest.getInitPrompt();
        ThrowUtils.throwIf(StrUtil.isBlank(initPrompt), ErrorCode.PARAMS_ERROR, "初始化 prompt 不能为空");
        
        // 构造入库对象
        App app = new App();
        BeanUtil.copyProperties(appAddRequest, app);
        app.setUserId(loginUser.getId());
        
        // 设置应用名称
        String appName = appAddRequest.getAppName();
        if (StrUtil.isNotBlank(appName)) {
            // 如果用户提供了应用名称，使用用户提供的名称
            app.setAppName(appName);
        } else {
            // 否则使用 initPrompt 前 12 位作为默认名称
            app.setAppName(initPrompt.substring(0, Math.min(initPrompt.length(), 12)));
        }
        
        // 设置代码生成类型
        String codeGenType = appAddRequest.getCodeGenType();
        if (StrUtil.isNotBlank(codeGenType)) {
            // 如果用户提供了代码生成类型，验证并使用
            CodeGenTypeEnum codeGenTypeEnum = CodeGenTypeEnum.getEnumByValue(codeGenType);
            if (codeGenTypeEnum == null) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "无效的代码生成类型: " + codeGenType);
            }
            app.setCodeGenType(codeGenType);
        } else {
            // 使用 AI 智能选择代码生成类型（多例模式）
            AiCodeGenTypeRoutingService aiCodeGenTypeRoutingService = aiCodeGenTypeRoutingServiceFactory.createAiCodeGenTypeRoutingService();
            CodeGenTypeEnum selectedCodeGenType = aiCodeGenTypeRoutingService.routeCodeGenType(initPrompt);
            app.setCodeGenType(selectedCodeGenType.getValue());
        }
        
        // 插入数据库
        boolean result = this.save(app);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        
        // 记录图片信息（如果有）
        if (CollUtil.isNotEmpty(appAddRequest.getImageIds())) {
            log.info("应用创建成功，ID: {}, 名称: {}, 类型: {} (图片转代码模式), 包含图片: {} 张", 
                     app.getId(), app.getAppName(), app.getCodeGenType(), appAddRequest.getImageIds().size());
        } else {
            log.info("应用创建成功，ID: {}, 名称: {}, 类型: {}", app.getId(), app.getAppName(), app.getCodeGenType());
        }
        
        return app.getId();
    }

    @Override
    public String deployApp(Long appId, User loginUser) {
        // 1. 参数校验
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用 ID 错误");
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR, "用户未登录");
        // 2. 查询应用信息
        App app = this.getById(appId);
        ThrowUtils.throwIf(app == null, ErrorCode.NOT_FOUND_ERROR, "应用不存在");
        // 3. 权限校验，仅本人可以部署自己的应用
        if (!app.getUserId().equals(loginUser.getId())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限部署该应用");
        }
        // 4. 检查是否已有 deployKey
        String deployKey = app.getDeployKey();
        // 如果没有，则生成 6 位 deployKey（字母 + 数字）
        if (StrUtil.isBlank(deployKey)) {
            deployKey = RandomUtil.randomString(6);
        }
        // 5. 获取代码生成类型，获取原始代码生成路径（应用访问目录）
        String codeGenType = app.getCodeGenType();
        String sourceDirName = codeGenType + "_" + appId;
        String sourceDirPath = AppConstant.CODE_OUTPUT_ROOT_DIR + File.separator + sourceDirName;
        // 6. 检查路径是否存在
        File sourceDir = new File(sourceDirPath);
        if (!sourceDir.exists() || !sourceDir.isDirectory()) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "应用代码路径不存在，请先生成应用");
        }
        // 7. Vue 项目特殊处理：执行构建
        CodeGenTypeEnum codeGenTypeEnum = CodeGenTypeEnum.getEnumByValue(codeGenType);
        if (codeGenTypeEnum == CodeGenTypeEnum.VUE_PROJECT) {
            // Vue 项目需要构建
            boolean buildSuccess = vueProjectBuilder.buildProject(sourceDirPath);
            ThrowUtils.throwIf(!buildSuccess, ErrorCode.SYSTEM_ERROR, "Vue 项目构建失败，请重试");
            // 检查 dist 目录是否存在
            File distDir = new File(sourceDirPath, "dist");
            ThrowUtils.throwIf(!distDir.exists(), ErrorCode.SYSTEM_ERROR, "Vue 项目构建完成但未生成 dist 目录");
            // 构建完成后，需要将构建后的文件复制到部署目录
            sourceDir = distDir;
        }
        // 8. 复制文件到部署目录：按版本快照保存
        String baseDeployDirPath = AppConstant.CODE_DEPLOY_ROOT_DIR + File.separator + deployKey;
        // 先确保根目录存在（兼容旧直链访问）
        try {
            FileUtil.mkdir(baseDeployDirPath);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "创建部署目录失败：" + e.getMessage());
        }
        try {
            // 记录一个在线版本以获取 versionId
            String appDeployUrl = String.format("%s/api/deploy/%s/", deployHost, deployKey);
            String appIdStr = String.valueOf(appId);
            String versionId;
            try {
                // 先发布版本元数据，拿到递增版本
                versionService.publish(appIdStr, null, "", appDeployUrl, null, false);
                versionId = versionService.getStore(appIdStr).getCurrentVersionId();
            } catch (Exception e) {
                log.warn("发布版本元数据失败，改为覆盖根目录 appId={} err={}", appId, e.getMessage());
                versionId = null;
            }

            if (versionId != null) {
                String versionDirPath = baseDeployDirPath + File.separator + "versions" + File.separator + versionId;
                FileUtil.copyContent(sourceDir, new File(versionDirPath), true);
                // 同步覆盖根目录为当前版本内容，保证 /deploy/{key}/ 也可访问到最新
                FileUtil.copyContent(new File(versionDirPath), new File(baseDeployDirPath), true);
            } else {
                // 旧行为：直接覆盖根目录
                FileUtil.copyContent(sourceDir, new File(baseDeployDirPath), true);
            }
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "应用部署失败：" + e.getMessage());
        }
        // 9. 更新数据库
        App updateApp = new App();
        updateApp.setId(appId);
        updateApp.setDeployKey(deployKey);
        updateApp.setDeployedTime(LocalDateTime.now());
        boolean updateResult = this.updateById(updateApp);
        ThrowUtils.throwIf(!updateResult, ErrorCode.OPERATION_ERROR, "更新应用部署信息失败");
        // 10. 构建应用访问 URL
        String appDeployUrl = String.format("%s/api/deploy/%s/latest/", deployHost, deployKey);
        // 11. 异步生成截图并且更新应用封面
        generateAppScreenshotAsync(appId, appDeployUrl);
        return appDeployUrl;
    }

    /**
     * 异步生成应用截图并更新封面
     *
     * @param appId  应用ID
     * @param appUrl 应用访问URL
     */
    @Override
    public void generateAppScreenshotAsync(Long appId, String appUrl) {
        // 使用虚拟线程并执行
        Thread.startVirtualThread(() -> {
            // 调用截图服务生成截图并上传
            String screenshotUrl = screenshotService.generateAndUploadScreenshot(appUrl);
            // 更新数据库的封面
            App updateApp = new App();
            updateApp.setId(appId);
            updateApp.setCover(screenshotUrl);
            boolean updated = this.updateById(updateApp);
            ThrowUtils.throwIf(!updated, ErrorCode.OPERATION_ERROR, "更新应用封面字段失败");
        });
    }

    @Override
    public AppVO getAppVO(App app) {
        if (app == null) {
            return null;
        }
        AppVO appVO = new AppVO();
        BeanUtil.copyProperties(app, appVO);
        // 关联查询用户信息
        Long userId = app.getUserId();
        if (userId != null) {
            User user = userService.getById(userId);
            UserVO userVO = userService.getUserVO(user);
            appVO.setUser(userVO);
        }
        // 查询应用的图片IDs（用于首次生成代码）
        List<AppImage> images = appImageMapper.selectListByQuery(
            QueryWrapper.create()
                .where(APP_IMAGE.APP_ID.eq(app.getId()))
                .and(APP_IMAGE.IS_DELETE.eq(0))
        );
        if (CollUtil.isNotEmpty(images)) {
            appVO.setImageIds(images.stream().map(AppImage::getId).collect(Collectors.toList()));
        }
        return appVO;
    }

    @Override
    public List<AppVO> getAppVOList(List<App> appList) {
        if (CollUtil.isEmpty(appList)) {
            return new ArrayList<>();
        }
        // 批量获取用户信息，避免 N+1 查询问题
        Set<Long> userIds = appList.stream()
                .map(App::getUserId)
                .collect(Collectors.toSet());
        Map<Long, UserVO> userVOMap = userService.listByIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, userService::getUserVO));
        return appList.stream().map(app -> {
            AppVO appVO = getAppVO(app);
            UserVO userVO = userVOMap.get(app.getUserId());
            appVO.setUser(userVO);
            return appVO;
        }).collect(Collectors.toList());
    }

    @Override
    public QueryWrapper getQueryWrapper(AppQueryRequest appQueryRequest) {
        if (appQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数为空");
        }
        Long id = appQueryRequest.getId();
        String appName = appQueryRequest.getAppName();
        String cover = appQueryRequest.getCover();
        String initPrompt = appQueryRequest.getInitPrompt();
        String codeGenType = appQueryRequest.getCodeGenType();
        String deployKey = appQueryRequest.getDeployKey();
        Integer priority = appQueryRequest.getPriority();
        Long userId = appQueryRequest.getUserId();
        String sortField = appQueryRequest.getSortField();
        String sortOrder = appQueryRequest.getSortOrder();
        QueryWrapper queryWrapper = QueryWrapper.create()
                .eq("id", id)
                .like("appName", appName)
                .like("cover", cover)
                .like("initPrompt", initPrompt)
                .eq("codeGenType", codeGenType)
                .eq("deployKey", deployKey)
                .eq("priority", priority)
                .eq("userId", userId);
        // 排序
        if (StrUtil.isNotBlank(sortField)) {
            queryWrapper.orderBy(sortField, "ascend".equals(sortOrder));
        } else {
            // 默认按创建时间降序排列
            queryWrapper.orderBy("createTime", false);
        }
        return queryWrapper;
    }

    /**
     * 删除应用时，关联删除对话历史
     *
     * @param id
     * @return
     */
    @Override
    public boolean removeById(Serializable id) {
        if (id == null) {
            return false;
        }
        long appId = Long.parseLong(id.toString());
        if (appId <= 0) {
            return false;
        }
        // 先删除关联的对话历史
        try {
            chatHistoryService.deleteByAppId(appId);
        } catch (Exception e) {
            log.error("删除应用关联的对话历史失败：{}", e.getMessage());
        }
        // 删除应用
        return super.removeById(id);
    }

    @Override
    public List<Map<String, Object>> getProjectFiles(Long appId) {
        List<Map<String, Object>> fileList = new ArrayList<>();
        
        log.info("🔍 [getProjectFiles] 开始获取项目文件列表，appId: {}", appId);
        
        // 获取应用信息
        App app = this.getById(appId);
        ThrowUtils.throwIf(app == null, ErrorCode.NOT_FOUND_ERROR, "应用不存在");
        
        String codeGenType = app.getCodeGenType();
        log.info("🔍 [getProjectFiles] 应用类型: {}", codeGenType);
        
        // 只有 vue_project 类型才需要读取文件列表
        if (!"vue_project".equals(codeGenType)) {
            log.warn("⚠️ [getProjectFiles] 应用类型不是 vue_project，返回空列表");
            return fileList;
        }
        
        // 构建项目路径
        String projectPath = AppConstant.CODE_OUTPUT_ROOT_DIR + "/vue_project_" + appId;
        File projectDir = new File(projectPath);
        
        log.info("🔍 [getProjectFiles] 项目路径: {}", projectPath);
        log.info("🔍 [getProjectFiles] 目录是否存在: {}", projectDir.exists());
        log.info("🔍 [getProjectFiles] 是否为目录: {}", projectDir.isDirectory());
        
        if (!projectDir.exists() || !projectDir.isDirectory()) {
            log.warn("⚠️ [getProjectFiles] 项目目录不存在或不是目录: {}", projectPath);
            
            // 列出父目录的内容，帮助诊断
            File parentDir = projectDir.getParentFile();
            if (parentDir != null && parentDir.exists()) {
                log.info("🔍 [getProjectFiles] 父目录内容:");
                File[] parentFiles = parentDir.listFiles();
                if (parentFiles != null) {
                    for (File f : parentFiles) {
                        log.info("  - {}", f.getName());
                    }
                }
            }
            
            return fileList;
        }
        
        // 列出项目根目录的内容
        File[] rootFiles = projectDir.listFiles();
        if (rootFiles != null) {
            log.info("🔍 [getProjectFiles] 项目根目录包含 {} 个文件/目录:", rootFiles.length);
            for (File f : rootFiles) {
                log.info("  - {} ({})", f.getName(), f.isDirectory() ? "目录" : "文件");
            }
        }
        
        // 递归读取项目文件
        readProjectFiles(projectDir, projectDir, fileList);
        
        log.info("✅ [getProjectFiles] 读取项目文件列表完成，共 {} 个文件", fileList.size());
        if (fileList.isEmpty()) {
            log.warn("⚠️ [getProjectFiles] 文件列表为空！请检查项目目录结构");
        } else {
            log.info("📁 [getProjectFiles] 文件列表:");
            for (Map<String, Object> file : fileList) {
                log.info("  - {}", file.get("name"));
            }
        }
        
        return fileList;
    }
    
    /**
     * 递归读取项目文件
     */
    private void readProjectFiles(File rootDir, File currentDir, List<Map<String, Object>> fileList) {
        File[] files = currentDir.listFiles();
        if (files == null) {
            return;
        }
        
        for (File file : files) {
            // 跳过 node_modules 和 dist 目录
            if (file.isDirectory()) {
                String dirName = file.getName();
                if ("node_modules".equals(dirName) || "dist".equals(dirName) || ".git".equals(dirName)) {
                    continue;
                }
                // 递归读取子目录
                readProjectFiles(rootDir, file, fileList);
            } else {
                // 读取文件内容
                try {
                    String relativePath = getRelativePath(rootDir, file);
                    String content = FileUtil.readUtf8String(file);
                    String language = getFileLanguage(file.getName());
                    
                    Map<String, Object> fileInfo = Map.of(
                        "id", "file-" + fileList.size(),
                        "name", relativePath,
                        "content", content,
                        "language", language
                    );
                    fileList.add(fileInfo);
                } catch (Exception e) {
                    log.error("读取文件失败: {}", file.getAbsolutePath(), e);
                }
            }
        }
    }
    
    /**
     * 获取相对路径
     */
    private String getRelativePath(File rootDir, File file) {
        String rootPath = rootDir.getAbsolutePath();
        String filePath = file.getAbsolutePath();
        return filePath.substring(rootPath.length() + 1).replace("\\", "/");
    }
    
    /**
     * 根据文件名获取语言类型
     */
    private String getFileLanguage(String filename) {
        String ext = "";
        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex > 0) {
            ext = filename.substring(dotIndex + 1).toLowerCase();
        }
        
        return switch (ext) {
            case "vue" -> "vue";
            case "js" -> "javascript";
            case "ts" -> "typescript";
            case "jsx" -> "jsx";
            case "tsx" -> "tsx";
            case "html" -> "html";
            case "css" -> "css";
            case "scss", "sass" -> "scss";
            case "json" -> "json";
            case "md" -> "markdown";
            case "yml", "yaml" -> "yaml";
            default -> "plaintext";
        };
    }
}
