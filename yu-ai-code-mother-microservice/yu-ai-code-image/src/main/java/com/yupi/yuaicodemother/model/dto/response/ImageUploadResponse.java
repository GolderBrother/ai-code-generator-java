package com.yupi.yuaicodemother.model.dto.response;

import lombok.Data;

/**
 * Image Upload Response DTO
 */
@Data
public class ImageUploadResponse {
    private Long imageId;
    private String filename;
    private Long fileSize;
    private String fileType;
    private String previewUrl;
    private Integer width;
    private Integer height;
    private String uploadStatus;
    private String uploadedAt;
}
