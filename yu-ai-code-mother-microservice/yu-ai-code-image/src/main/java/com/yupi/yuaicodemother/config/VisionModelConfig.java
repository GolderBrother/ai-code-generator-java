package com.yupi.yuaicodemother.config;

import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Vision Model Configuration for Image-to-Code Generation
 * 
 * Configures LangChain4j ChatLanguageModel to use Qwen-VL-Max
 * for analyzing UI screenshots and generating code.
 */
@Slf4j
@Configuration
public class VisionModelConfig {
    
    @Value("${langchain4j.open-ai.chat-model.api-key}")
    private String apiKey;
    
    @Value("${langchain4j.open-ai.chat-model.base-url}")
    private String baseUrl;
    
    @Value("${langchain4j.open-ai.chat-model.model-name:qwen-vl-max}")
    private String modelName;
    
    @Value("${langchain4j.open-ai.chat-model.timeout:60s}")
    private Duration timeout;
    
    @Value("${langchain4j.open-ai.chat-model.temperature:0.1}")
    private Double temperature;
    
    @Value("${langchain4j.open-ai.chat-model.max-tokens:8192}")
    private Integer maxTokens;
    
    /**
     * Creates vision chat model bean for code generation
     * Only created when qwen-vl provider is selected
     */
    @Bean(name = "visionChatModel")
    @ConditionalOnProperty(
        prefix = "code-generation",
        name = "provider",
        havingValue = "qwen-vl"
    )
    public ChatLanguageModel visionChatModel() {
        log.info("Initializing vision chat model: model={}, baseUrl={}", 
                 modelName, baseUrl);
        
        return OpenAiChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName(modelName)
                .timeout(timeout)
                .temperature(temperature)
                .maxTokens(maxTokens)
                .logRequests(true)
                .logResponses(true)
                .build();
    }
}
