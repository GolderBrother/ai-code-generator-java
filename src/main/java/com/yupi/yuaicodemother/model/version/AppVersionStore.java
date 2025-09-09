package com.yupi.yuaicodemother.model.version;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 应用的版本存储视图（JSON 序列化到文件）
 */
@Data
public class AppVersionStore {

    /**
     * 应用ID（字符串，避免精度问题）
     */
    private String appId;

    /**
     * 当前线上版本ID
     */
    private String currentVersionId;

    /**
     * 最近稳定版本ID
     */
    private String lastStableVersionId;

    /**
     * 版本列表
     */
    private List<AppVersionMeta> versions = new ArrayList<>();
}


