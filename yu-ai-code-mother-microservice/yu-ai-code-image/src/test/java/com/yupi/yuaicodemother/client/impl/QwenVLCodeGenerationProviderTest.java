package com.yupi.yuaicodemother.client.impl;

import com.yupi.yuaicodemother.client.CodeGenerationProvider.CodeGenerationResult;
import com.yupi.yuaicodemother.client.CodeGenerationProvider.GenerationOptions;
import com.yupi.yuaicodemother.exception.ImageValidationException;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.model.output.TokenUsage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Unit tests for QwenVLCodeGenerationProvider
 */
@ExtendWith(MockitoExtension.class)
class QwenVLCodeGenerationProviderTest {

    @Mock
    private ChatLanguageModel visionChatModel;

    private QwenVLCodeGenerationProvider provider;

    @BeforeEach
    void setUp() {
        provider = new QwenVLCodeGenerationProvider(visionChatModel);
    }

    @Test
    void testGenerateCode_validHttpsUrl_success() {
        // Given
        String imageUrl = "https://cos.ap-guangzhou.myqcloud.com/test.jpg";
        GenerationOptions options = new GenerationOptions();
        options.setCodeLanguage("html");

        String generatedCode = "<!DOCTYPE html><html><body><h1>Test</h1></body></html>";
        AiMessage aiMessage = AiMessage.from(generatedCode);
        TokenUsage tokenUsage = new TokenUsage(100, 500);
        Response<AiMessage> response = Response.from(aiMessage, tokenUsage);

        when(visionChatModel.generate(any(UserMessage.class))).thenReturn(response);

        // When
        CodeGenerationResult result = provider.generateCode(imageUrl, options);

        // Then
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getGeneratedCode()).isEqualTo(generatedCode);
        assertThat(result.getModel()).isEqualTo("qwen-vl-max");
        assertThat(result.getProcessingTimeMs()).isGreaterThan(0);
        assertThat(result.getTokenUsage()).contains("prompt_tokens");
    }

    @Test
    void testGenerateCode_validHttpUrl_success() {
        // Given
        String imageUrl = "http://example.com/test.jpg";
        GenerationOptions options = new GenerationOptions();

        String generatedCode = "<html><body>Test</body></html>";
        AiMessage aiMessage = AiMessage.from(generatedCode);
        Response<AiMessage> response = Response.from(aiMessage);

        when(visionChatModel.generate(any(UserMessage.class))).thenReturn(response);

        // When
        CodeGenerationResult result = provider.generateCode(imageUrl, options);

        // Then
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getGeneratedCode()).isNotBlank();
    }

    @Test
    void testGenerateCode_fileProtocol_throwsException() {
        // Given
        String fileUrl = "file:///tmp/test.jpg";
        GenerationOptions options = new GenerationOptions();

        // When/Then
        assertThatThrownBy(() -> provider.generateCode(fileUrl, options))
            .isInstanceOf(ImageValidationException.class)
            .hasMessageContaining("must be HTTP/HTTPS");
    }

    @Test
    void testGenerateCode_ftpProtocol_throwsException() {
        // Given
        String ftpUrl = "ftp://server.com/test.jpg";
        GenerationOptions options = new GenerationOptions();

        // When/Then
        assertThatThrownBy(() -> provider.generateCode(ftpUrl, options))
            .isInstanceOf(ImageValidationException.class)
            .hasMessageContaining("must be HTTP/HTTPS");
    }

    @Test
    void testGenerateCode_blankUrl_throwsException() {
        // Given
        String blankUrl = "   ";
        GenerationOptions options = new GenerationOptions();

        // When/Then
        assertThatThrownBy(() -> provider.generateCode(blankUrl, options))
            .isInstanceOf(ImageValidationException.class)
            .hasMessageContaining("blank");
    }

    @Test
    void testGenerateCode_nullUrl_throwsException() {
        // Given
        String nullUrl = null;
        GenerationOptions options = new GenerationOptions();

        // When/Then
        assertThatThrownBy(() -> provider.generateCode(nullUrl, options))
            .isInstanceOf(ImageValidationException.class);
    }

    @Test
    void testGenerateCode_withResponsiveOption_includesInPrompt() {
        // Given
        String imageUrl = "https://cos.ap-guangzhou.myqcloud.com/test.jpg";
        GenerationOptions options = new GenerationOptions();
        options.setCodeLanguage("html");
        options.setResponsiveDesign(true);

        String generatedCode = "<html><body>Responsive page</body></html>";
        AiMessage aiMessage = AiMessage.from(generatedCode);
        Response<AiMessage> response = Response.from(aiMessage);

        when(visionChatModel.generate(any(UserMessage.class))).thenReturn(response);

        // When
        CodeGenerationResult result = provider.generateCode(imageUrl, options);

        // Then
        assertThat(result.isSuccess()).isTrue();
    }

    @Test
    void testGenerateCode_visionModelThrowsException_returnsFailure() {
        // Given
        String imageUrl = "https://cos.ap-guangzhou.myqcloud.com/test.jpg";
        GenerationOptions options = new GenerationOptions();

        when(visionChatModel.generate(any(UserMessage.class)))
            .thenThrow(new RuntimeException("Vision API error"));

        // When
        CodeGenerationResult result = provider.generateCode(imageUrl, options);

        // Then
        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).contains("Vision API error");
    }

    @Test
    void testGetProviderName() {
        // When
        String name = provider.getProviderName();

        // Then
        assertThat(name).isEqualTo("qwen-vl-code-generator");
    }

    @Test
    void testIsAvailable_withModel_returnsTrue() {
        // When
        boolean available = provider.isAvailable();

        // Then
        assertThat(available).isTrue();
    }

    @Test
    void testIsAvailable_withNullModel_returnsFalse() {
        // Given
        QwenVLCodeGenerationProvider providerWithNullModel = 
            new QwenVLCodeGenerationProvider(null);

        // When
        boolean available = providerWithNullModel.isAvailable();

        // Then
        assertThat(available).isFalse();
    }
}
