package com.yupi.yuaicodemother.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.yupi.yuaicodemother.ai.VisionAnalysisService;
import com.yupi.yuaicodemother.exception.BusinessException;
import com.yupi.yuaicodemother.exception.ErrorCode;
import com.yupi.yuaicodemother.exception.ImageProcessingException;
import com.yupi.yuaicodemother.mapper.AppImageMapper;
import com.yupi.yuaicodemother.model.entity.AppImage;
import com.yupi.yuaicodemother.service.ImageAnalysisService;
import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.ImageContent;
import dev.langchain4j.data.message.TextContent;
import dev.langchain4j.data.message.UserMessage;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import jakarta.annotation.PostConstruct;

/**
 * 图片分析服务实现
 * 
 * 使用本地临时文件存储方式处理图片，避免base64编码导致的payload过大问题：
 * 1. 从COS URL下载图片到本地临时文件
 * 2. 将文件路径转换为file:// URI
 * 3. 发送给视觉模型进行分析
 * 4. 分析完成后自动清理临时文件（finally块保证）
 * 
 * 优势：
 * - 消除base64编码33%的大小增长，避免超过API输入长度限制（129024字符）
 * - 支持分析更大的图片（最大10MB）
 * - 降低内存使用（不需要在内存中保存大字符串）
 * 
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Service
@Slf4j
public class ImageAnalysisServiceImpl implements ImageAnalysisService {

    private static final int MAX_RETRIES = 3;
    private static final long RETRY_DELAY_MS = 1000;

    @Resource
    private VisionAnalysisService visionAnalysisService;

    @Resource
    private AppImageMapper appImageMapper;
    
    /**
     * 服务器基础URL（用于将相对路径转换为完整URL）
     */
    @org.springframework.beans.factory.annotation.Value("${app.base-url}")
    private String baseUrl;
    
    /**
     * 临时文件目录（用于视觉模型图片分析）
     */
    @org.springframework.beans.factory.annotation.Value("${app.temp-dir}")
    private String tempDirPath;

    /**
     * 图片分析提示词模板（简化版，减少token消耗）
     */
    private static final String ANALYSIS_PROMPT = """
            请分析以下网页设计图片，提取关键设计要素用于生成代码：
            1. 布局：页面类型、布局方式、区域划分
            2. 风格：配色方案、设计风格、视觉特点
            3. 组件：导航栏、按钮、卡片、表单、图标等UI组件
            4. 交互：可点击元素、悬停效果、动画
            5. 内容：标题层级、文本、图片、数据展示
            6. 响应式：是否需要响应式、移动端适配
            """;

    @Override
    public String analyzeImages(List<Long> imageIds) {
        if (CollUtil.isEmpty(imageIds)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片ID列表不能为空");
        }

        // 限制图片数量（qwen-vl-max-2025-08-13最多支持10张）
        if (imageIds.size() > 10) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "最多支持分析10张图片");
        }

        // 临时文件列表，用于清理
        List<File> tempFiles = new ArrayList<>();
        
        try {
            // 1. 获取图片信息
            List<AppImage> images = appImageMapper.selectListByIds(imageIds);
            if (CollUtil.isEmpty(images)) {
                throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "未找到图片信息");
            }

            log.info("开始分析 {} 张图片（本地文件模式）", images.size());

            // 2. 构建多模态消息内容
            List<Content> contents = new ArrayList<>();
            
            // 2.1 添加文本提示词
            TextContent textContent = TextContent.from(ANALYSIS_PROMPT);
            contents.add(textContent);
            
            // 2.2 添加图片内容（使用本地文件）
            for (int i = 0; i < images.size(); i++) {
                AppImage image = images.get(i);
                String imageUrl = image.getImageUrl();
                
                // URL验证和转换
                if (StrUtil.isBlank(imageUrl)) {
                    throw ImageProcessingException.invalidUrl("图片URL为空");
                }
                
                // 如果是相对路径，转换为完整URL
                if (!imageUrl.startsWith("http://") && !imageUrl.startsWith("https://")) {
                    // 去除开头的斜杠（如果有）
                    String relativePath = imageUrl.startsWith("/") ? imageUrl.substring(1) : imageUrl;
                    imageUrl = baseUrl + "/" + relativePath;
                    log.info("相对路径已转换为完整URL: {} -> {}", image.getImageUrl(), imageUrl);
                }
                
                // 最终URL验证
                if (!imageUrl.startsWith("http://") && !imageUrl.startsWith("https://")) {
                    log.error("URL转换后仍不是有效的HTTP/HTTPS地址: {}", imageUrl);
                    throw ImageProcessingException.invalidUrl("图片URL必须是完整的HTTP/HTTPS地址: " + imageUrl);
                }
                
                try {
                    // 检测MIME类型
                    String mimeType = detectMimeType(imageUrl);
                    
                    // 下载图片到本地临时文件
                    File tempFile = downloadToLocalFile(imageUrl, mimeType);
                    tempFiles.add(tempFile);
                    
                    // 创建文件URI
                    String fileUri = createFileUri(tempFile);
                    
                    // 使用文件URI创建ImageContent
                    ImageContent imageContent = ImageContent.from(fileUri);
                    contents.add(imageContent);
                    
                    log.info("添加本地文件图片 {}/{}: url={}, localFile={}, fileUri={}, size={}bytes, mimeType={}", 
                             i + 1, images.size(), imageUrl, tempFile.getAbsolutePath(), 
                             fileUri, tempFile.length(), mimeType);
                    
                } catch (IOException e) {
                    log.error("下载图片到本地文件失败: url={}, error={}", imageUrl, e.getMessage());
                    throw ImageProcessingException.downloadFailed(imageUrl, e);
                }
                
                // 如果有用户描述，作为额外的文本内容添加
                if (image.getDescription() != null && !image.getDescription().isEmpty()) {
                    TextContent descContent = TextContent.from(
                        String.format("图片 %d 用户描述：%s", i + 1, image.getDescription())
                    );
                    contents.add(descContent);
                }
            }

            // 2.3 构建UserMessage
            UserMessage userMessage = UserMessage.from(contents);

            // 3. 调用视觉模型（带重试逻辑）
            log.info("调用视觉模型分析图片（本地文件模式），imageIds={}, imageCount={}, contentCount={}, tempFiles={}", 
                     imageIds, images.size(), contents.size(), tempFiles.size());
            
            return callVisionModelWithRetry(userMessage, imageIds);

        } catch (ImageProcessingException e) {
            log.error("图片处理异常: imageIds={}, error={}", imageIds, e.getMessage());
            throw e;
        } catch (BusinessException e) {
            log.error("业务异常: imageIds={}, error={}", imageIds, e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("图片分析失败: imageIds={}, errorType={}, errorMessage={}", 
                     imageIds, e.getClass().getSimpleName(), e.getMessage(), e);
            
            // 解析异常信息，提供更友好的错误提示
            String errorMsg = e.getMessage();
            if (errorMsg != null) {
                if (errorMsg.contains("Arrearage") || errorMsg.contains("Access denied")) {
                    throw new BusinessException(ErrorCode.OPERATION_ERROR, 
                        "AI 视觉服务账户欠费或权限不足，请联系管理员充值");
                } else if (errorMsg.contains("InvalidRequestException")) {
                    throw new BusinessException(ErrorCode.OPERATION_ERROR, 
                        "AI 视觉服务调用失败，请检查图片格式或稍后重试");
                } else if (errorMsg.contains("timeout") || errorMsg.contains("timed out")) {
                    throw new BusinessException(ErrorCode.OPERATION_ERROR, 
                        "AI 视觉服务响应超时，请稍后重试");
                }
            }
            
            throw ImageProcessingException.analysisFailed(e.getMessage(), e);
        } finally {
            // 确保临时文件被清理（无论成功还是失败）
            cleanupTempFiles(tempFiles);
        }
    }

    /**
     * 调用视觉模型（带重试逻辑）
     */
    private String callVisionModelWithRetry(UserMessage userMessage, List<Long> imageIds) {
        int retryCount = 0;
        Exception lastException = null;
        
        while (retryCount < MAX_RETRIES) {
            try {
                long startTime = System.currentTimeMillis();
                String analysisResult = visionAnalysisService.analyzeImage(userMessage);
                long duration = System.currentTimeMillis() - startTime;
                
                // 验证响应内容
                validateVisionModelResponse(analysisResult, imageIds);
                
                log.info("图片分析完成: imageIds={}, duration={}ms, resultLength={}, retries={}", 
                         imageIds, duration, analysisResult.length(), retryCount);
                
                return analysisResult;
                
            } catch (Exception e) {
                lastException = e;
                retryCount++;
                
                String errorMsg = e.getMessage();
                
                // 配额错误 - 不重试
                if (errorMsg != null && (errorMsg.contains("insufficient_quota") || 
                                       errorMsg.contains("Arrearage") ||
                                       errorMsg.contains("Access denied"))) {
                    log.error("Vision model quota exhausted: {}", errorMsg);
                    throw new BusinessException(ErrorCode.OPERATION_ERROR, 
                        "AI 视觉服务配额已用尽，请联系管理员充值或稍后重试");
                }
                
                // 响应验证错误 - 可能重试
                if (e instanceof BusinessException && 
                    e.getMessage().contains("无法访问图片")) {
                    log.warn("Vision model cannot access image, retry {}/{}: {}", 
                            retryCount, MAX_RETRIES, errorMsg);
                    if (retryCount >= MAX_RETRIES) {
                        throw new BusinessException(ErrorCode.OPERATION_ERROR,
                            "AI 无法访问图片，请检查图片格式和网络连接");
                    }
                }
                
                // 超时错误 - 重试
                if (errorMsg != null && (errorMsg.contains("timeout") || 
                                        errorMsg.contains("timed out") ||
                                        errorMsg.contains("connection"))) {
                    log.warn("Vision model timeout/connection error, retry {}/{}: {}", 
                            retryCount, MAX_RETRIES, errorMsg);
                    if (retryCount >= MAX_RETRIES) {
                        throw new BusinessException(ErrorCode.OPERATION_ERROR, 
                            "AI 服务响应超时，请稍后重试");
                    }
                } else if (retryCount >= MAX_RETRIES) {
                    // 其他错误且达到最大重试次数
                    break;
                }
                
                // 指数退避
                try {
                    long delay = RETRY_DELAY_MS * retryCount;
                    log.info("等待 {}ms 后重试...", delay);
                    Thread.sleep(delay);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new BusinessException(ErrorCode.OPERATION_ERROR, "图片分析被中断");
                }
            }
        }
        
        // 所有重试都失败
        log.error("Vision analysis failed after {} retries: {}", 
                 MAX_RETRIES, lastException.getMessage());
        throw ImageProcessingException.analysisFailed(
            "图片分析失败，请检查图片格式或稍后重试", lastException);
    }
    
    /**
     * 验证视觉模型响应内容
     */
    private void validateVisionModelResponse(String analysisResult, List<Long> imageIds) {
        if (analysisResult == null || analysisResult.trim().isEmpty()) {
            log.error("Vision model returned empty response for imageIds={}", imageIds);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, 
                "图片分析结果为空，请重试");
        }
        
        // 检测错误短语
        String lowerResult = analysisResult.toLowerCase();
        if (lowerResult.contains("无法直接查看或分析图片") ||
            lowerResult.contains("cannot view the image") ||
            lowerResult.contains("i cannot") ||
            lowerResult.contains("unable to view")) {
            
            String preview = analysisResult.substring(0, Math.min(200, analysisResult.length()));
            log.warn("Vision model returned error response for imageIds={}: {}", 
                    imageIds, preview);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, 
                "AI 无法访问图片，请检查图片格式和网络连接");
        }
        
        // 检测异常短响应（可能是错误）
        if (analysisResult.length() < 100) {
            log.warn("Vision model returned suspiciously short response ({} chars) for imageIds={}: {}", 
                    analysisResult.length(), imageIds, analysisResult);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, 
                "图片分析结果异常，请重新上传图片或稍后重试");
        }
    }

    /**
     * 从URL下载图片到内存
     * 
     * @deprecated 已废弃，改用 downloadToLocalFile() 下载到本地文件以避免base64编码的大小限制
     * @param imageUrl COS图片URL
     * @return 图片字节数组
     * @throws IOException 下载失败
     */
    @Deprecated
    private byte[] downloadImageFromUrl(String imageUrl) throws IOException {
        log.info("开始下载图片: {}", imageUrl);
        
        URL url = new URL(imageUrl);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        
        try {
            // 设置超时（避免长时间等待）
            connection.setConnectTimeout(10000); // 10秒
            connection.setReadTimeout(30000);    // 30秒
            
            // 检查响应码
            int responseCode = connection.getResponseCode();
            if (responseCode != 200) {
                throw new IOException(String.format(
                    "下载图片失败: HTTP %d for %s", responseCode, imageUrl));
            }
            
            // 检查Content-Type
            String contentType = connection.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                throw new IOException(String.format(
                    "URL不是图片: Content-Type=%s, url=%s", contentType, imageUrl));
            }
            
            // 检查Content-Length（避免超大文件）
            long contentLength = connection.getContentLengthLong();
            if (contentLength > 10 * 1024 * 1024) { // 10MB限制
                throw new IOException(String.format(
                    "图片文件过大: %d bytes (max 10MB)", contentLength));
            }
            
            // 读取图片数据
            try (InputStream inputStream = connection.getInputStream()) {
                byte[] imageBytes = inputStream.readAllBytes();
                log.info("图片下载成功: url={}, size={} bytes", imageUrl, imageBytes.length);
                return imageBytes;
            }
            
        } finally {
            connection.disconnect();
        }
    }
    
    /**
     * 根据URL扩展名检测MIME类型
     * 
     * @param imageUrl 图片URL
     * @return MIME类型字符串（如 "image/png"）
     */
    private String detectMimeType(String imageUrl) {
        String lowerUrl = imageUrl.toLowerCase();
        
        if (lowerUrl.endsWith(".png")) {
            return "image/png";
        } else if (lowerUrl.endsWith(".jpg") || lowerUrl.endsWith(".jpeg")) {
            return "image/jpeg";
        } else if (lowerUrl.endsWith(".gif")) {
            return "image/gif";
        } else if (lowerUrl.endsWith(".webp")) {
            return "image/webp";
        } else if (lowerUrl.endsWith(".bmp")) {
            return "image/bmp";
        } else {
            // 默认返回 PNG（最通用）
            log.warn("无法检测图片类型，默认使用 image/png: {}", imageUrl);
            return "image/png";
        }
    }
    
    /**
     * 将图片字节数组编码为Base64字符串
     * 
     * @deprecated 已废弃，新实现直接使用本地文件，不需要base64编码
     * @param imageBytes 图片字节数组
     * @return Base64编码字符串
     */
    @Deprecated
    private String encodeToBase64(byte[] imageBytes) {
        return Base64.getEncoder().encodeToString(imageBytes);
    }
    
    /**
     * 构建Data URL
     * 
     * @deprecated 已废弃，新实现使用file://协议的文件URI
     * @param mimeType MIME类型（如 "image/png"）
     * @param base64Data Base64编码的图片数据
     * @return Data URL字符串
     */
    @Deprecated
    private String createDataUrl(String mimeType, String base64Data) {
        return String.format("data:%s;base64,%s", mimeType, base64Data);
    }

    @Override
    public String analyzeImage(Long imageId) {
        return analyzeImages(List.of(imageId));
    }
    
    /**
     * 启动时清理孤儿临时文件
     * 用于清理上次运行时可能遗留的临时文件（如服务器崩溃导致的）
     */
    @PostConstruct
    public void init() {
        try {
            File tempDir = new File(tempDirPath, "vision-analysis");
            if (tempDir.exists() && tempDir.isDirectory()) {
                File[] files = tempDir.listFiles();
                int count = 0;
                if (files != null) {
                    for (File file : files) {
                        if (file.isFile() && file.delete()) {
                            count++;
                        }
                    }
                }
                log.info("启动清理完成: 已删除 {} 个孤儿临时文件 from {}", count, tempDir.getAbsolutePath());
            } else {
                log.info("临时目录不存在或为空，跳过启动清理: {}", tempDir.getAbsolutePath());
            }
        } catch (Exception e) {
            log.warn("启动清理临时文件失败（非致命错误，继续启动）: {}", e.getMessage());
        }
    }
    
    /**
     * 下载图片到本地临时文件
     * 
     * @param imageUrl COS图片URL
     * @param mimeType MIME类型（用于确定文件扩展名）
     * @return 本地临时文件对象
     * @throws IOException 下载或保存失败
     */
    private File downloadToLocalFile(String imageUrl, String mimeType) throws IOException {
        log.info("开始下载图片到本地文件: url={}, mimeType={}", imageUrl, mimeType);
        
        // 1. 确保临时目录存在
        File tempDir = new File(tempDirPath, "vision-analysis");
        if (!tempDir.exists()) {
            boolean created = tempDir.mkdirs();
            if (!created) {
                throw new IOException("无法创建临时目录: " + tempDir.getAbsolutePath());
            }
            log.info("创建临时目录: {}", tempDir.getAbsolutePath());
        }
        
        // 2. 生成唯一文件名（UUID + 扩展名）
        String extension = getExtensionFromMimeType(mimeType);
        String filename = UUID.randomUUID().toString() + "." + extension;
        File tempFile = new File(tempDir, filename);
        
        // 3. 下载图片
        URL url = new URL(imageUrl);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        
        try {
            // 设置超时
            connection.setConnectTimeout(10000); // 10秒
            connection.setReadTimeout(30000);    // 30秒
            
            // 检查响应码
            int responseCode = connection.getResponseCode();
            if (responseCode != 200) {
                throw new IOException(String.format(
                    "下载图片失败: HTTP %d for %s", responseCode, imageUrl));
            }
            
            // 检查Content-Type
            String contentType = connection.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                throw new IOException(String.format(
                    "URL不是图片: Content-Type=%s, url=%s", contentType, imageUrl));
            }
            
            // 检查Content-Length（避免超大文件）
            long contentLength = connection.getContentLengthLong();
            if (contentLength > 10 * 1024 * 1024) { // 10MB限制
                throw new IOException(String.format(
                    "图片文件过大: %d bytes (max 10MB)", contentLength));
            }
            
            // 4. 保存到本地文件
            try (InputStream inputStream = connection.getInputStream();
                 FileOutputStream outputStream = new FileOutputStream(tempFile)) {
                
                byte[] buffer = new byte[8192];
                int bytesRead;
                long totalBytes = 0;
                
                while ((bytesRead = inputStream.read(buffer)) != -1) {
                    outputStream.write(buffer, 0, bytesRead);
                    totalBytes += bytesRead;
                }
                
                log.info("图片下载成功: url={}, localFile={}, size={} bytes", 
                         imageUrl, tempFile.getAbsolutePath(), totalBytes);
                
                return tempFile;
            }
            
        } catch (IOException e) {
            // 下载失败时删除可能创建的临时文件
            if (tempFile.exists()) {
                tempFile.delete();
            }
            throw e;
        } finally {
            connection.disconnect();
        }
    }
    
    /**
     * 根据MIME类型获取文件扩展名
     */
    private String getExtensionFromMimeType(String mimeType) {
        if (mimeType == null) {
            return "png";
        }
        
        return switch (mimeType.toLowerCase()) {
            case "image/png" -> "png";
            case "image/jpeg", "image/jpg" -> "jpg";
            case "image/gif" -> "gif";
            case "image/webp" -> "webp";
            case "image/bmp" -> "bmp";
            default -> "png";
        };
    }
    
    /**
     * 创建文件URI（file://协议）
     * 
     * @param file 本地文件对象
     * @return 文件URI字符串
     */
    private String createFileUri(File file) {
        // 获取绝对路径并转换为URI格式
        String absolutePath = file.getAbsolutePath();
        
        // Windows路径处理：将反斜杠替换为正斜杠
        String uriPath = absolutePath.replace("\\", "/");
        
        // 添加file://协议前缀
        // 注意：Unix路径已经以/开头，Windows路径如C:/...也符合URI规范
        String fileUri = "file://" + (uriPath.startsWith("/") ? "" : "/") + uriPath;
        
        log.debug("创建文件URI: {} -> {}", absolutePath, fileUri);
        
        return fileUri;
    }
    
    /**
     * 清理临时文件列表
     * 
     * @param tempFiles 需要清理的临时文件列表
     */
    private void cleanupTempFiles(List<File> tempFiles) {
        if (tempFiles == null || tempFiles.isEmpty()) {
            return;
        }
        
        int deletedCount = 0;
        int failedCount = 0;
        
        for (File file : tempFiles) {
            if (file != null && file.exists()) {
                boolean deleted = file.delete();
                if (deleted) {
                    deletedCount++;
                    log.debug("已删除临时文件: {}", file.getAbsolutePath());
                } else {
                    failedCount++;
                    log.warn("删除临时文件失败: {}", file.getAbsolutePath());
                }
            }
        }
        
        log.info("临时文件清理完成: 成功={}, 失败={}, 总数={}", 
                 deletedCount, failedCount, tempFiles.size());
    }
}
