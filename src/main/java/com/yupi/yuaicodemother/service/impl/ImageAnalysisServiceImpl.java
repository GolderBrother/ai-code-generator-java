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
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 图片分析服务实现
 * 
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Service
@Slf4j
public class ImageAnalysisServiceImpl implements ImageAnalysisService {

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
     * 图片分析提示词模板
     */
    private static final String ANALYSIS_PROMPT = """
            请详细分析以下网页设计图片，提取关键的设计要素，用于生成网站代码。
            
            请按照以下结构进行分析：
            
            1. **整体布局**：
               - 页面类型（首页/详情页/列表页等）
               - 布局方式（单栏/双栏/多栏/网格等）
               - 主要区域划分（头部/导航/内容区/侧边栏/底部等）
            
            2. **设计风格**：
               - 主色调和配色方案
               - 设计风格（现代/简约/商务/创意等）
               - 视觉特点
            
            3. **组件清单**：
               - 导航栏（位置、样式、菜单项）
               - 按钮（样式、颜色、位置）
               - 卡片/列表（布局、内容结构）
               - 表单（输入框、选择器等）
               - 图片/图标（位置、大小）
               - 其他UI组件
            
            4. **交互元素**：
               - 可点击元素
               - 悬停效果
               - 动画效果
            
            5. **内容结构**：
               - 标题层级
               - 文本内容
               - 图片内容
               - 数据展示方式
            
            6. **响应式设计**：
               - 是否需要响应式
               - 移动端适配要点
            
            请用清晰、结构化的方式描述，便于AI理解并生成相应的代码。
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

            // 2. 构建分析提示词（包含图片URL）
            StringBuilder promptBuilder = new StringBuilder();
            promptBuilder.append(ANALYSIS_PROMPT);
            promptBuilder.append("\n\n");
            promptBuilder.append("请分析以下图片：\n\n");
            
            // 添加图片URL(将相对路径转换为完整URL)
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
                
                promptBuilder.append(String.format("图片 %d：%s\n", i + 1, imageUrl));
                if (image.getDescription() != null && !image.getDescription().isEmpty()) {
                    promptBuilder.append("用户描述：").append(image.getDescription()).append("\n");
                }
                promptBuilder.append("\n");
                
                log.info("添加图片 {} (已验证URL格式): {}", i + 1, imageUrl);
            }

            // 3. 调用视觉模型
            String prompt = promptBuilder.toString();
            log.info("调用视觉模型分析图片，imageIds={}, imageCount={}, promptLength={}", 
                     imageIds, images.size(), prompt.length());
            
            long startTime = System.currentTimeMillis();
            String analysisResult = visionAnalysisService.analyzeImage(prompt);
            long duration = System.currentTimeMillis() - startTime;
            
            log.info("图片分析完成: imageIds={}, duration={}ms, resultLength={}", 
                     imageIds, duration, analysisResult.length());
            
            return analysisResult;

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

    @Override
    public String analyzeImage(Long imageId) {
        return analyzeImages(List.of(imageId));
    }
}
