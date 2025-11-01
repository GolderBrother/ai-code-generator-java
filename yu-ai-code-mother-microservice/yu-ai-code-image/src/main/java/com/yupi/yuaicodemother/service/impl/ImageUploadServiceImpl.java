package com.yupi.yuaicodemother.service.impl;

import com.yupi.yuaicodemother.exception.ImageValidationException;
import com.yupi.yuaicodemother.model.entity.ImageUpload;
import com.yupi.yuaicodemother.model.enums.UploadStatus;
import com.yupi.yuaicodemother.repository.ImageUploadRepository;
import com.yupi.yuaicodemother.service.FileStorageService;
import com.yupi.yuaicodemother.service.ImageUploadService;
import com.yupi.yuaicodemother.service.QuotaService;
import com.yupi.yuaicodemother.util.FileValidationUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/**
 * Image Upload Service Implementation
 */
@Slf4j
@Service
public class ImageUploadServiceImpl implements ImageUploadService {

    private final ImageUploadRepository imageUploadRepository;
    private final FileStorageService fileStorageService;
    private final QuotaService quotaService;

    public ImageUploadServiceImpl(ImageUploadRepository imageUploadRepository,
                                  FileStorageService fileStorageService,
                                  QuotaService quotaService) {
        this.imageUploadRepository = imageUploadRepository;
        this.fileStorageService = fileStorageService;
        this.quotaService = quotaService;
    }

    @Override
    @Transactional
    public ImageUpload uploadImage(MultipartFile file, Long userId) {
        log.info("Uploading image for user {}: {}", userId, file.getOriginalFilename());
        
        // Check quota before processing
        quotaService.checkAndIncrementQuota(userId);
        
        // Validate image file
        FileValidationUtil.validateImageFile(file);
        
        // Get image dimensions
        int[] dimensions = FileValidationUtil.getImageDimensions(file);
        
        // Create upload record
        ImageUpload upload = new ImageUpload();
        upload.setUserId(userId);
        upload.setFilename(file.getOriginalFilename());
        upload.setFileSize(file.getSize());
        upload.setFileType(file.getContentType());
        upload.setWidth(dimensions[0]);
        upload.setHeight(dimensions[1]);
        upload.setUploadStatus(UploadStatus.UPLOADING);
        
        try {
            // Store file
            String storagePath = fileStorageService.storeFile(file, userId);
            upload.setStoragePath(storagePath);
            
            // Get file URL
            String fileUrl = fileStorageService.getFileUrl(storagePath);
            upload.setStorageUrl(fileUrl);
            
            // Mark as completed
            upload.setUploadStatus(UploadStatus.COMPLETED);
            
            ImageUpload saved = imageUploadRepository.save(upload);
            log.info("Image uploaded successfully: ID={}, Path={}", saved.getId(), storagePath);
            return saved;
            
        } catch (Exception e) {
            upload.setUploadStatus(UploadStatus.FAILED);
            imageUploadRepository.save(upload);
            log.error("Failed to upload image: {}", e.getMessage(), e);
            throw new ImageValidationException("Failed to upload image: " + e.getMessage());
        }
    }

    @Override
    public ImageUpload getUpload(Long uploadId, Long userId) {
        return imageUploadRepository.findByIdAndUserIdAndDeletedFalse(uploadId, userId)
                .orElseThrow(() -> new ImageValidationException(
                    "Image not found or access denied", "NOT_FOUND"));
    }
}
