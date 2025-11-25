package com.yupi.yuaicodemother.service.impl;

import com.yupi.yuaicodemother.client.CodeGenerationProvider;
import com.yupi.yuaicodemother.client.CodeGenerationProvider.CodeGenerationResult;
import com.yupi.yuaicodemother.client.CodeGenerationProvider.GenerationOptions;
import com.yupi.yuaicodemother.exception.AIServiceException;
import com.yupi.yuaicodemother.exception.ImageValidationException;
import com.yupi.yuaicodemother.model.entity.CodeGeneration;
import com.yupi.yuaicodemother.model.entity.ImageUpload;
import com.yupi.yuaicodemother.model.enums.GenerationStatus;
import com.yupi.yuaicodemother.repository.CodeGenerationRepository;
import com.yupi.yuaicodemother.repository.ImageUploadRepository;
import com.yupi.yuaicodemother.service.CodeGenerationService;
import com.yupi.yuaicodemother.service.FileStorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Code Generation Service Implementation
 */
@Slf4j
@Service
public class CodeGenerationServiceImpl implements CodeGenerationService {

    private final CodeGenerationRepository codeGenerationRepository;
    private final ImageUploadRepository imageUploadRepository;
    private final FileStorageService fileStorageService;
    private final CodeGenerationProvider codeGenerationProvider;

    public CodeGenerationServiceImpl(CodeGenerationRepository codeGenerationRepository,
                                     ImageUploadRepository imageUploadRepository,
                                     FileStorageService fileStorageService,
                                     CodeGenerationProvider codeGenerationProvider) {
        this.codeGenerationRepository = codeGenerationRepository;
        this.imageUploadRepository = imageUploadRepository;
        this.fileStorageService = fileStorageService;
        this.codeGenerationProvider = codeGenerationProvider;
    }

    @Override
    @Transactional
    public CodeGeneration generateCode(Long imageId, Long userId, GenerationOptions options) {
        log.info("Generating code for image {} by user {}", imageId, userId);
        
        // Get image upload
        ImageUpload imageUpload = imageUploadRepository.findByIdAndUserIdAndDeletedFalse(imageId, userId)
                .orElseThrow(() -> new ImageValidationException("Image not found", "NOT_FOUND"));
        
        // Check if already generated
        codeGenerationRepository.findByImageIdAndDeletedFalse(imageId)
                .ifPresent(existing -> {
                    throw new ImageValidationException(
                        "Code already generated for this image. Generation ID: " + existing.getId(),
                        "ALREADY_GENERATED"
                    );
                });
        
        // Create generation record
        CodeGeneration generation = new CodeGeneration();
        generation.setImageId(imageId);
        generation.setUserId(userId);
        generation.setCodeLanguage(options.getCodeLanguage());
        generation.setGenerationStatus(GenerationStatus.PROCESSING);
        generation.setAiProvider(codeGenerationProvider.getProviderName());
        generation.setGeneratedCode(""); // Temporary
        
        CodeGeneration saved = codeGenerationRepository.save(generation);
        
        try {
            // Get COS image URL directly from database
            String cosImageUrl = imageUpload.getStorageUrl();
            log.info("Using COS image URL for code generation: {}", cosImageUrl);
            
            // Call AI service
            long startTime = System.currentTimeMillis();
            CodeGenerationResult result = codeGenerationProvider.generateCode(cosImageUrl, options);
            long processingTime = System.currentTimeMillis() - startTime;
            
            if (!result.isSuccess()) {
                throw new AIServiceException(result.getErrorMessage(), "AI_GENERATION_FAILED");
            }
            
            // Update generation record
            saved.setGeneratedCode(result.getGeneratedCode());
            saved.setAiModel(result.getModel());
            saved.setProcessingTimeMs((int) processingTime);
            saved.setTokenUsage(result.getTokenUsage());
            saved.setGenerationStatus(GenerationStatus.COMPLETED);
            
            CodeGeneration completed = codeGenerationRepository.save(saved);
            log.info("Code generation completed: ID={}, Time={}ms", completed.getId(), processingTime);
            return completed;
            
        } catch (Exception e) {
            // Mark as failed
            saved.setGenerationStatus(GenerationStatus.FAILED);
            saved.setErrorMessage(e.getMessage());
            codeGenerationRepository.save(saved);
            
            log.error("Code generation failed: {}", e.getMessage(), e);
            throw new AIServiceException("Code generation failed: " + e.getMessage(), e);
        }
    }

    @Override
    public CodeGeneration getGeneration(Long generationId, Long userId) {
        return codeGenerationRepository.findByIdAndUserIdAndDeletedFalse(generationId, userId)
                .orElseThrow(() -> new ImageValidationException(
                    "Generation not found or access denied", "NOT_FOUND"));
    }

    @Override
    @Transactional
    public void deleteGeneration(Long generationId, Long userId) {
        CodeGeneration generation = getGeneration(generationId, userId);
        generation.setDeleted(true);
        codeGenerationRepository.save(generation);
        log.info("Generation {} soft deleted by user {}", generationId, userId);
    }
}
