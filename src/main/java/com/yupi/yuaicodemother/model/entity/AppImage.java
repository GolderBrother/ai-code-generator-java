package com.yupi.yuaicodemother.model.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 应用图片实体
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Data
@Table("app_image")
public class AppImage implements Serializable {

    /**
     * id
     */
    @Id(keyType = KeyType.Auto)
    private Long id;

    /**
     * 应用 id
     */
    private Long appId;

    /**
     * 用户 id
     */
    private Long userId;

    /**
     * 图片名称
     */
    private String imageName;

    /**
     * 图片路径
     */
    private String imagePath;

    /**
     * 图片URL
     */
    private String imageUrl;

    /**
     * 图片大小（字节）
     */
    private Long imageSize;

    /**
     * 图片类型
     */
    private String imageType;

    /**
     * 图片描述
     */
    private String description;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 是否删除
     */
    private Integer isDelete;

    private static final long serialVersionUID = 1L;
}