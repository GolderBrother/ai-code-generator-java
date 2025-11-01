package com.yupi.yuaicodemother.repository;

import com.yupi.yuaicodemother.model.entity.ImageUpload;
import com.yupi.yuaicodemother.model.enums.UploadStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Image Upload Repository
 */
@Repository
public interface ImageUploadRepository extends JpaRepository<ImageUpload, Long> {
    
    /**
     * Find by ID and user ID (for security)
     */
    Optional<ImageUpload> findByIdAndUserIdAndDeletedFalse(Long id, Long userId);
    
    /**
     * Find all by user ID
     */
    List<ImageUpload> findByUserIdAndDeletedFalseOrderByCreatedAtDesc(Long userId);
    
    /**
     * Find by status
     */
    List<ImageUpload> findByUploadStatusAndDeletedFalse(UploadStatus status);
    
    /**
     * Find old uploads for cleanup (30 days)
     */
    List<ImageUpload> findByCreatedAtBeforeAndDeletedFalse(LocalDateTime before);
}
