package com.yupi.yuaicodemother.model.version;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 单个版本的元数据
 */
@Data
public class AppVersionMeta {

    /**
     * 版本唯一标识（雪花ID或时间戳字符串）
     */
    private String versionId;

    /**
     * 版本号（递增的整数）
     */
    private long versionCode;

    /**
     * 版本名称（可读）
     */
    private String versionName;

    /**
     * 版本状态：draft/online/offline
     */
    private String status;

    /**
     * 是否稳定版
     */
    private boolean stable;

    /**
     * 预览地址（静态预览）
     */
    private String previewUrl;

    /**
     * 部署地址（线上）
     */
    private String deployUrl;

    /**
     * 变更说明
     */
    private String changelog;

    /** 发布人用户名 */
    private String author;

    /**
     * 创建时间
     */
    private LocalDateTime createdTime;
}


