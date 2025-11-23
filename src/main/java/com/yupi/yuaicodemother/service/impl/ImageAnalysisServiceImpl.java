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

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

/**
 * 图片分析服务实现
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

        try {
            // 1. 获取图片信息
            List<AppImage> images = appImageMapper.selectListByIds(imageIds);
            if (CollUtil.isEmpty(images)) {
                throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "未找到图片信息");
            }

            log.info("开始分析 {} 张图片", images.size());

            // 2. 构建多模态消息内容
            List<Content> contents = new ArrayList<>();
            
            // 2.1 添加文本提示词
            TextContent textContent = TextContent.from(ANALYSIS_PROMPT);
            contents.add(textContent);
            
            // 2.2 添加图片内容（使用Base64编码）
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
                    // NEW: 下载图片到内存
                    byte[] imageBytes = downloadImageFromUrl(imageUrl);
                    
                    // NEW: 检测MIME类型
                    String mimeType = detectMimeType(imageUrl);
                    
                    // NEW: Base64编码
                    String base64Data = encodeToBase64(imageBytes);
                    
                    // NEW: 构建Data URL
                    String dataUrl = createDataUrl(mimeType, base64Data);
                    
                    // MODIFIED: 使用Data URL而不是HTTP URL
                    ImageContent imageContent = ImageContent.from(dataUrl);
                    contents.add(imageContent);
                    
                    log.info("添加Base64编码图片 {}/{}: url={}, size={}bytes, base64Length={}, mimeType={}", 
                             i + 1, images.size(), imageUrl, imageBytes.length, 
                             base64Data.length(), mimeType);
                    
                } catch (IOException e) {
                    log.error("下载或编码图片失败: url={}, error={}", imageUrl, e.getMessage());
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
            log.info("调用视觉模型分析图片（Base64模式），imageIds={}, imageCount={}, contentCount={}", 
                     imageIds, images.size(), contents.size());
            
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
     * @param imageUrl COS图片URL
     * @return 图片字节数组
     * @throws IOException 下载失败
     */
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
     * @param imageBytes 图片字节数组
     * @return Base64编码字符串
     */
    private String encodeToBase64(byte[] imageBytes) {
        return Base64.getEncoder().encodeToString(imageBytes);
    }
    
    /**
     * 构建Data URL
     * 
     * @param mimeType MIME类型（如 "image/png"）
     * @param base64Data Base64编码的图片数据
     * @return Data URL字符串
     */
    private String createDataUrl(String mimeType, String base64Data) {
        return String.format("data:%s;base64,%s", mimeType, base64Data);
    }

    @Override
    public String analyzeImage(Long imageId) {
        return analyzeImages(List.of(imageId));
    }
}
