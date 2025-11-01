package com.yupi.yuaicodemother.service.impl;

import com.yupi.yuaicodemother.exception.StorageException;
import com.yupi.yuaicodemother.service.FileStorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * Local File Storage Service Implementation
 * For development environment
 */
@Slf4j
@Service
@ConditionalOnProperty(name = "file.storage.local.enabled", havingValue = "true")
public class LocalFileStorageService implements FileStorageService {

    @Value("${file.storage.local.basePath:./upload/images}")
    private String basePath;

    @Override
    public String storeFile(MultipartFile file, Long userId) {
        try {
            return storeFile(file.getInputStream(), file.getOriginalFilename(), userId);
        } catch (IOException e) {
            throw new StorageException("Failed to store file: " + file.getOriginalFilename(), e);
        }
    }

    @Override
    public String storeFile(InputStream inputStream, String filename, Long userId) {
        try {
            // Create user directory
            Path userDir = Paths.get(basePath, userId.toString());
            Files.createDirectories(userDir);
            
            // Generate unique filename
            String extension = getFileExtension(filename);
            String uniqueFilename = System.currentTimeMillis() + "-" + UUID.randomUUID() + extension;
            Path filePath = userDir.resolve(uniqueFilename);
            
            // Store file
            Files.copy(inputStream, filePath, StandardCopyOption.REPLACE_EXISTING);
            
            String storagePath = userId + "/" + uniqueFilename;
            log.info("File stored locally: {}", storagePath);
            return storagePath;
            
        } catch (IOException e) {
            throw new StorageException("Failed to store file: " + filename, e);
        }
    }

    @Override
    public String getFileUrl(String storagePath) {
        // For local storage, return file:// URL
        return "file://" + Paths.get(basePath, storagePath).toAbsolutePath();
    }

    @Override
    public void deleteFile(String storagePath) {
        try {
            Path filePath = Paths.get(basePath, storagePath);
            Files.deleteIfExists(filePath);
            log.info("File deleted: {}", storagePath);
        } catch (IOException e) {
            log.error("Failed to delete file: {}", storagePath, e);
        }
    }

    @Override
    public boolean fileExists(String storagePath) {
        return Files.exists(Paths.get(basePath, storagePath));
    }

    private String getFileExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf("."));
    }
}
