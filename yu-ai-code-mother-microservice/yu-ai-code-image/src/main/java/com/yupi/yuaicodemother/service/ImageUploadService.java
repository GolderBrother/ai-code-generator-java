package com.yupi.yuaicodemother.service;

import com.yupi.yuaicodemother.model.entity.ImageUpload;
import org.springframework.web.multipart.MultipartFile;

/**
 * Image Upload Service Interface
 */
public interface ImageUploadService {
    
    /**
     * Upload image file
     */
    ImageUpload uploadImage(MultipartFile file, Long userId);
    
    /**
     * Get upload by ID
     */
    ImageUpload getUpload(Long uploadId, Long userId);
}
