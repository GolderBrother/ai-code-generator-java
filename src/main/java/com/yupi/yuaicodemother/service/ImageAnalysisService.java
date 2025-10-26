package com.yupi.yuaicodemother.service;

import java.util.List;

/**
 * 图片分析服务
 * 使用视觉理解模型分析图片内容
 * 
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
public interface ImageAnalysisService {

    /**
     * 分析图片并生成详细描述
     * 用于辅助代码生成，提取图片中的设计要素
     * 
     * @param imageIds 图片ID列表
     * @return 图片分析结果（包含设计要素、布局、颜色、组件等信息）
     */
    String analyzeImages(List<Long> imageIds);

    /**
     * 分析单张图片
     * 
     * @param imageId 图片ID
     * @return 图片分析结果
     */
    String analyzeImage(Long imageId);
}
