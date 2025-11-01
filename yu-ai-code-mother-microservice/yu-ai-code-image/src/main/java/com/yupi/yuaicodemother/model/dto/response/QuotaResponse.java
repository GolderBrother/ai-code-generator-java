package com.yupi.yuaicodemother.model.dto.response;

import lombok.Data;

/**
 * Quota Response DTO
 */
@Data
public class QuotaResponse {
    private Integer dailyLimit;
    private Integer usedToday;
    private Integer remaining;
    private String resetAt;
}
