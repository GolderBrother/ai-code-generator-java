package com.yupi.yuaicodemother.config;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * 视觉理解模型配置
 * 用于图片识别和分析，支持多模态输入
 * 
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Configuration
@ConfigurationProperties(prefix = "langchain4j.open-ai.vision-chat-model")
@Data
public class VisionChatModelConfig {

    private String baseUrl;

    private String apiKey;

    private String modelName;

    private Integer maxTokens;

    private Double temperature;

    private Boolean logRequests = false;

    private Boolean logResponses = false;

    private String timeout = "30s"; // 默认30秒超时

    /**
     * 创建视觉理解模型
     * 支持图片URL输入，用于分析图片内容
     */
    @Bean
    public ChatModel visionChatModel() {
        // 解析timeout配置 (支持 "30s", "1m" 等格式)
        Duration timeoutDuration = Duration.parse("PT" + timeout.toUpperCase());
        
        return OpenAiChatModel.builder()
                .apiKey(apiKey)
                .modelName(modelName)
                .baseUrl(baseUrl)
                .maxTokens(maxTokens)
                .temperature(temperature)
                .timeout(timeoutDuration)
                .logRequests(logRequests)
                .logResponses(logResponses)
                .build();
    }
}
