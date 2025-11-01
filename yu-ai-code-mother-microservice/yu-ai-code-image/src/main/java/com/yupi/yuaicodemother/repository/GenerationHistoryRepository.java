package com.yupi.yuaicodemother.repository;

import com.yupi.yuaicodemother.model.entity.GenerationHistory;
import com.yupi.yuaicodemother.model.enums.ActionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Generation History Repository
 */
@Repository
public interface GenerationHistoryRepository extends JpaRepository<GenerationHistory, Long> {
    
    /**
     * Find user's history
     */
    List<GenerationHistory> findByUserIdOrderByActionTimestampDesc(Long userId);
    
    /**
     * Find by generation ID
     */
    List<GenerationHistory> findByGenerationIdOrderByActionTimestampDesc(Long generationId);
    
    /**
     * Find by user and action type
     */
    List<GenerationHistory> findByUserIdAndActionTypeOrderByActionTimestampDesc(
        Long userId, ActionType actionType);
    
    /**
     * Delete old history records (90 days)
     */
    void deleteByActionTimestampBefore(LocalDateTime before);
}
