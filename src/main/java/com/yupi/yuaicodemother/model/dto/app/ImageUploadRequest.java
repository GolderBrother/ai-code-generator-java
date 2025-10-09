package com.yupi.yuaicodemother.model.dto.app;

import lombok.Data;

import java.io.Serializable;

/**
 * 图片上传请求
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Data
public class ImageUploadRequest implements Serializable {

    /**
     * 应用ID
     */
    private Long appId;

    /**
     * 图片描述
     */
    private String description;

    private static final long serialVersionUID = 1L;
}