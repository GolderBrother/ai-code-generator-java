package com.yupi.yuaicodemother.model.enums;

import lombok.Getter;

/**
 * Vue 模板类型枚举
 */
@Getter
public enum VueTemplateTypeEnum {

    /**
     * 官方最新模板 - 使用最新的 Vue CLI 默认配置
     */
    OFFICIAL("official", "官方最新模板", "vue", new String[]{
        "--typescript", "--router", "--pinia", "--eslint"
    });

    /**
     * 模板标识
     */
    private final String code;

    /**
     * 模板名称
     */
    private final String name;

    /**
     * Vite模板名称
     */
    private final String viteTemplate;

    /**
     * CLI参数 - 使用最常用的配置组合
     */
    private final String[] cliArgs;

    VueTemplateTypeEnum(String code, String name, String viteTemplate, String[] cliArgs) {
        this.code = code;
        this.name = name;
        this.viteTemplate = viteTemplate;
        this.cliArgs = cliArgs;
    }

    /**
     * 获取默认模板
     */
    public static VueTemplateTypeEnum getDefault() {
        return OFFICIAL;
    }
}