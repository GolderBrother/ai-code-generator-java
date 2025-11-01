package com.yupi.yuaicodemother.repository;

import com.yupi.yuaicodemother.model.entity.BatchGeneration;
import com.yupi.yuaicodemother.model.enums.BatchStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Batch Generation Repository
 */
@Repository
public interface BatchGenerationRepository extends JpaRepository<BatchGeneration, Long> {
    
    /**
     * Find by ID and user ID (for security)
     */
    Optional<BatchGeneration> findByIdAndUserIdAndDeletedFalse(Long id, Long userId);
    
    /**
     * Find user's batches
     */
    List<BatchGeneration> findByUserIdAndDeletedFalseOrderByCreatedAtDesc(Long userId);
    
    /**
     * Find by status
     */
    List<BatchGeneration> findByStatusAndDeletedFalse(BatchStatus status);
}
