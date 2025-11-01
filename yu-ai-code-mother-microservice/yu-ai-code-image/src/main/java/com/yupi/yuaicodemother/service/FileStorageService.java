package com.yupi.yuaicodemother.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

/**
 * File Storage Service Interface
 * Supports both local filesystem and Aliyun OSS
 */
public interface FileStorageService {
    
    /**
     * Store uploaded file
     * @param file uploaded file
     * @param userId user ID
     * @return storage path
     */
    String storeFile(MultipartFile file, Long userId);
    
    /**
     * Store file from input stream
     * @param inputStream file input stream
     * @param filename original filename
     * @param userId user ID
     * @return storage path
     */
    String storeFile(InputStream inputStream, String filename, Long userId);
    
    /**
     * Get file URL for access
     * @param storagePath storage path
     * @return accessible URL (presigned for OSS)
     */
    String getFileUrl(String storagePath);
    
    /**
     * Delete file
     * @param storagePath storage path
     */
    void deleteFile(String storagePath);
    
    /**
     * Check if file exists
     * @param storagePath storage path
     * @return true if exists
     */
    boolean fileExists(String storagePath);
}
