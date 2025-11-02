package com.yupi.yuaicodemother.model.dto.app;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 应用创建请求
 */
@Data
public class AppAddRequest implements Serializable {

    /**
     * 应用初始化的 prompt
     */
    private String initPrompt;

    /**
     * 应用名称
     */
    private String appName;

    /**
     * 代码生成类型
     */
    private String codeGenType;

    /**
     * 图片ID列表
     */
    private List<Long> imageIds;

    private static final long serialVersionUID = 1L;
} 