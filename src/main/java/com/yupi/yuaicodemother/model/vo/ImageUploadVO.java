package com.yupi.yuaicodemother.model.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 图片上传响应
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Data
public class ImageUploadVO implements Serializable {

    /**
     * 图片ID
     */
    private String id;

    /**
     * 图片URL
     */
    private String url;

    /**
     * 图片名称
     */
    private String name;

    /**
     * 图片大小（字节）
     */
    private Long size;

    /**
     * 图片类型
     */
    private String type;

    private static final long serialVersionUID = 1L;
}