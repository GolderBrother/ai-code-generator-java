package com.yupi.yuaicodemother.ai;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.service.AiServices;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 视觉分析服务工厂
 * 
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Slf4j
@Configuration
public class VisionAnalysisServiceFactory {

    @Resource
    private ChatModel visionChatModel;

    /**
     * 创建视觉分析服务实例
     */
    @Bean
    public VisionAnalysisService visionAnalysisService() {
        return AiServices.builder(VisionAnalysisService.class)
                .chatModel(visionChatModel)
                .build();
    }
}
