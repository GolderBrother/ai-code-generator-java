package com.yupi.yuaicodemother.ai;

import dev.langchain4j.service.UserMessage;

/**
 * 视觉分析AI服务
 * 用于调用视觉理解模型分析图片
 * 
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
public interface VisionAnalysisService {

    /**
     * 分析图片内容
     * 
     * @param prompt 分析提示词（包含图片URL）
     * @return 分析结果
     */
    String analyzeImage(@UserMessage String prompt);
}
