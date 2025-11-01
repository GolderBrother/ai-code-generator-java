package com.yupi.yuaicodemother.service;

import com.yupi.yuaicodemother.client.CodeGenerationProvider.GenerationOptions;
import com.yupi.yuaicodemother.model.entity.CodeGeneration;

/**
 * Code Generation Service Interface
 */
public interface CodeGenerationService {
    
    /**
     * Generate code from uploaded image
     */
    CodeGeneration generateCode(Long imageId, Long userId, GenerationOptions options);
    
    /**
     * Get generation result
     */
    CodeGeneration getGeneration(Long generationId, Long userId);
    
    /**
     * Delete generation
     */
    void deleteGeneration(Long generationId, Long userId);
}
