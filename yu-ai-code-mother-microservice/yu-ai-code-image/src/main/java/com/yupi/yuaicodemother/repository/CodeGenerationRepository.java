package com.yupi.yuaicodemother.repository;

import com.yupi.yuaicodemother.model.entity.CodeGeneration;
import com.yupi.yuaicodemother.model.enums.GenerationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Code Generation Repository
 */
@Repository
public interface CodeGenerationRepository extends JpaRepository<CodeGeneration, Long> {
    
    /**
     * Find by ID and user ID (for security)
     */
    Optional<CodeGeneration> findByIdAndUserIdAndDeletedFalse(Long id, Long userId);
    
    /**
     * Find by image ID
     */
    Optional<CodeGeneration> findByImageIdAndDeletedFalse(Long imageId);
    
    /**
     * Find user's generations with pagination
     */
    Page<CodeGeneration> findByUserIdAndDeletedFalseOrderByCreatedAtDesc(Long userId, Pageable pageable);
    
    /**
     * Find by user and status
     */
    Page<CodeGeneration> findByUserIdAndGenerationStatusAndDeletedFalse(
        Long userId, GenerationStatus status, Pageable pageable);
    
    /**
     * Count user's generations today for quota check
     */
    @Query("SELECT COUNT(c) FROM CodeGeneration c WHERE c.userId = :userId " +
           "AND c.createdAt >= :startOfDay AND c.deleted = false")
    Long countTodayGenerations(Long userId, LocalDateTime startOfDay);
    
    /**
     * Find generations for cleanup
     */
    List<CodeGeneration> findByCreatedAtBeforeAndDeletedFalse(LocalDateTime before);
}
