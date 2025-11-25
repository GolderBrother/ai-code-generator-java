package com.yupi.yuaicodemother.client.impl;

import com.yupi.yuaicodemother.client.CodeGenerationProvider;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Mock AI Provider for Development/Testing
 * Returns sample HTML code without calling real AI service
 */
@Slf4j
@Component
public class MockAIProvider implements CodeGenerationProvider {

    @Override
    public CodeGenerationResult generateCode(String imageUrl, GenerationOptions options) {
        log.info("Mock AI Provider: Would analyze image at {}", imageUrl);
        
        // Simulate processing time
        try {
            Thread.sleep(2000); // 2 seconds
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        CodeGenerationResult result = new CodeGenerationResult();
        result.setSuccess(true);
        result.setModel("mock-model-v1");
        result.setProcessingTimeMs(2000);
        result.setTokenUsage("{\"prompt_tokens\": 100, \"completion_tokens\": 500}");
        
        // Generate sample HTML based on language
        String code = generateSampleCode(options.getCodeLanguage());
        result.setGeneratedCode(code);
        
        return result;
    }

    @Override
    public String getProviderName() {
        return "mock-ai-provider";
    }
    
    @Override
    public boolean isAvailable() {
        return true; // Mock is always available
    }

    private String generateSampleCode(String language) {
        if ("vue".equalsIgnoreCase(language)) {
            return """
                <template>
                  <div class="container">
                    <h1>Generated Vue Component</h1>
                    <p>This is a mock-generated Vue component from the uploaded screenshot.</p>
                    <button @click="handleClick">Click Me</button>
                  </div>
                </template>
                
                <script setup>
                const handleClick = () => {
                  console.log('Button clicked!');
                };
                </script>
                
                <style scoped>
                .container {
                  padding: 20px;
                  max-width: 800px;
                  margin: 0 auto;
                }
                
                h1 {
                  color: #333;
                  font-size: 24px;
                }
                
                button {
                  padding: 10px 20px;
                  background-color: #007bff;
                  color: white;
                  border: none;
                  border-radius: 4px;
                  cursor: pointer;
                }
                
                button:hover {
                  background-color: #0056b3;
                }
                </style>
                """;
        } else {
            return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>Generated Page</title>
                    <style>
                        body {
                            font-family: Arial, sans-serif;
                            line-height: 1.6;
                            margin: 0;
                            padding: 20px;
                            background-color: #f4f4f4;
                        }
                        
                        .container {
                            max-width: 800px;
                            margin: 0 auto;
                            background-color: white;
                            padding: 30px;
                            border-radius: 8px;
                            box-shadow: 0 2px 4px rgba(0,0,0,0.1);
                        }
                        
                        h1 {
                            color: #333;
                            border-bottom: 2px solid #007bff;
                            padding-bottom: 10px;
                        }
                        
                        p {
                            color: #666;
                            margin: 15px 0;
                        }
                        
                        .btn {
                            display: inline-block;
                            padding: 10px 20px;
                            background-color: #007bff;
                            color: white;
                            text-decoration: none;
                            border-radius: 4px;
                            transition: background-color 0.3s;
                        }
                        
                        .btn:hover {
                            background-color: #0056b3;
                        }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <h1>Generated from Screenshot</h1>
                        <p>This is a mock HTML page generated from your uploaded screenshot.</p>
                        <p>In production, this would be replaced with actual AI-generated code based on the UI elements detected in your image.</p>
                        <a href="#" class="btn">Call to Action</a>
                    </div>
                </body>
                </html>
                """;
        }
    }
}
