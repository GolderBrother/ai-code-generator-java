package com.yupi.yuaicodemother.controller;

import com.yupi.yuaicodemother.client.CodeGenerationProvider.GenerationOptions;
import com.yupi.yuaicodemother.model.dto.common.BaseResponse;
import com.yupi.yuaicodemother.model.dto.request.GenerateCodeRequest;
import com.yupi.yuaicodemother.model.dto.response.*;
import com.yupi.yuaicodemother.model.entity.CodeGeneration;
import com.yupi.yuaicodemother.model.entity.ImageUpload;
import com.yupi.yuaicodemother.service.CodeGenerationService;
import com.yupi.yuaicodemother.service.ImageUploadService;
import com.yupi.yuaicodemother.service.QuotaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Image to Code Controller
 * Main REST API endpoints for image upload and code generation
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/image-to-code")
@Tag(name = "Image to Code", description = "Image to Code Generation API")
public class ImageToCodeController {

    private final ImageUploadService imageUploadService;
    private final CodeGenerationService codeGenerationService;
    private final QuotaService quotaService;

    public ImageToCodeController(ImageUploadService imageUploadService,
                                 CodeGenerationService codeGenerationService,
                                 QuotaService quotaService) {
        this.imageUploadService = imageUploadService;
        this.codeGenerationService = codeGenerationService;
        this.quotaService = quotaService;
    }

    /**
     * Upload single image
     * POST /api/v1/image-to-code/upload
     */
    @PostMapping("/upload")
    @Operation(summary = "Upload a single image", description = "Upload screenshot image (PNG, JPG, JPEG, WebP) up to 10MB")
    public BaseResponse<ImageUploadResponse> uploadImage(
            @RequestParam("file") MultipartFile file,
            Authentication authentication) {
        
        Long userId = getUserId(authentication);
        log.info("Upload request from user {}: {}", userId, file.getOriginalFilename());
        
        ImageUpload upload = imageUploadService.uploadImage(file, userId);
        
        ImageUploadResponse response = new ImageUploadResponse();
        response.setImageId(upload.getId());
        response.setFilename(upload.getFilename());
        response.setFileSize(upload.getFileSize());
        response.setFileType(upload.getFileType());
        response.setPreviewUrl(upload.getStorageUrl());
        response.setWidth(upload.getWidth());
        response.setHeight(upload.getHeight());
        response.setUploadStatus(upload.getUploadStatus().name());
        response.setUploadedAt(formatDateTime(upload.getCreatedAt()));
        
        return BaseResponse.success(response);
    }

    /**
     * Generate code from uploaded image
     * POST /api/v1/image-to-code/generate/{imageId}
     */
    @PostMapping("/generate/{imageId}")
    @Operation(summary = "Generate code from uploaded image", description = "Process an uploaded image and generate frontend code")
    public BaseResponse<CodeGenerationResponse> generateCode(
            @PathVariable Long imageId,
            @RequestBody(required = false) GenerateCodeRequest request,
            Authentication authentication) {
        
        Long userId = getUserId(authentication);
        log.info("Generate code request from user {} for image {}", userId, imageId);
        
        // Build options
        GenerationOptions options = new GenerationOptions();
        if (request != null) {
            options.setCodeLanguage(request.getCodeLanguage());
            options.setIncludeComments(request.getIncludeComments());
            options.setResponsiveDesign(request.getResponsiveDesign());
            options.setAccessibility(request.getAccessibility());
        }
        
        // Generate code
        CodeGeneration generation = codeGenerationService.generateCode(imageId, userId, options);
        
        CodeGenerationResponse response = new CodeGenerationResponse();
        response.setGenerationId(generation.getId());
        response.setStatus(generation.getGenerationStatus().name());
        response.setEstimatedTime(15); // Default estimate
        
        return BaseResponse.success(response);
    }

    /**
     * Get generation result
     * GET /api/v1/image-to-code/generation/{generationId}
     */
    @GetMapping("/generation/{generationId}")
    @Operation(summary = "Get generation result", description = "Retrieve generated code and metadata")
    public BaseResponse<GenerationDetailResponse> getGeneration(
            @PathVariable Long generationId,
            Authentication authentication) {
        
        Long userId = getUserId(authentication);
        log.info("Get generation request from user {} for generation {}", userId, generationId);
        
        CodeGeneration generation = codeGenerationService.getGeneration(generationId, userId);
        
        GenerationDetailResponse response = new GenerationDetailResponse();
        response.setGenerationId(generation.getId());
        response.setImageId(generation.getImageId());
        response.setGeneratedCode(generation.getGeneratedCode());
        response.setCodeLanguage(generation.getCodeLanguage());
        response.setStatus(generation.getGenerationStatus().name());
        response.setAiProvider(generation.getAiProvider());
        response.setProcessingTimeMs(generation.getProcessingTimeMs());
        response.setQualityScore(generation.getQualityScore() != null ? 
            generation.getQualityScore().doubleValue() : null);
        response.setErrorMessage(generation.getErrorMessage());
        response.setCreatedAt(formatDateTime(generation.getCreatedAt()));
        
        return BaseResponse.success(response);
    }

    /**
     * Delete generation
     * DELETE /api/v1/image-to-code/generation/{generationId}
     */
    @DeleteMapping("/generation/{generationId}")
    @Operation(summary = "Delete a generation", description = "Soft delete a code generation record")
    public BaseResponse<String> deleteGeneration(
            @PathVariable Long generationId,
            Authentication authentication) {
        
        Long userId = getUserId(authentication);
        log.info("Delete generation request from user {} for generation {}", userId, generationId);
        
        codeGenerationService.deleteGeneration(generationId, userId);
        
        return BaseResponse.success("Generation deleted successfully");
    }

    /**
     * Get user's daily quota status
     * GET /api/v1/image-to-code/quota
     */
    @GetMapping("/quota")
    @Operation(summary = "Get user's daily quota status", description = "Check remaining daily generation quota")
    public BaseResponse<QuotaResponse> getQuota(Authentication authentication) {
        
        Long userId = getUserId(authentication);
        
        int dailyLimit = 100; // From config
        int usedToday = quotaService.getCurrentUsage(userId);
        int remaining = quotaService.getRemainingQuota(userId);
        
        QuotaResponse response = new QuotaResponse();
        response.setDailyLimit(dailyLimit);
        response.setUsedToday(usedToday);
        response.setRemaining(remaining);
        response.setResetAt(LocalDate.now().plusDays(1).atStartOfDay().toString());
        
        return BaseResponse.success(response);
    }

    /**
     * Extract user ID from authentication
     * In production, this would extract from Spring Security context
     */
    private Long getUserId(Authentication authentication) {
        // For development/testing, return mock user ID
        // In production, extract from authentication.getPrincipal()
        if (authentication != null && authentication.getName() != null) {
            try {
                return Long.parseLong(authentication.getName());
            } catch (NumberFormatException e) {
                log.warn("Cannot parse user ID from authentication, using default");
            }
        }
        return 1L; // Mock user ID for testing
    }

    private String formatDateTime(LocalDateTime dateTime) {
        if (dateTime == null) return null;
        return dateTime.format(DateTimeFormatter.ISO_DATE_TIME);
    }
}
