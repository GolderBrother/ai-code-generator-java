package com.yupi.yuaicodemother.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * MCP Server 模板视图对象
 */
@Data
public class McpTemplateVO implements Serializable {

    /**
     * 模板ID
     */
    private Long id;

    /**
     * 模板标识
     */
    private String templateKey;

    /**
     * 模板名称
     */
    private String name;

    /**
     * 模板描述
     */
    private String description;

    /**
     * 传输方式
     */
    private String transportType;

    /**
     * 模板图标
     */
    private String icon;

    /**
     * 模板分类
     */
    private String category;

    /**
     * 默认 STDIO 配置
     */
    private StdioTemplateConfig stdio;

    /**
     * 默认 HTTP 配置
     */
    private HttpTemplateConfig http;

    /**
     * 需要配置的参数说明
     */
    private List<ConfigParam> configParams;

    /**
     * 文档链接 URL
     */
    private String documentationUrl;

    /**
     * STDIO 模板配置
     */
    @Data
    public static class StdioTemplateConfig implements Serializable {
        private String command;
        private List<String> args;
        private Map<String, String> env;
        private String workingDirectory;
        private static final long serialVersionUID = 1L;
    }

    /**
     * HTTP 模板配置
     */
    @Data
    public static class HttpTemplateConfig implements Serializable {
        private String url;
        private Map<String, String> headers;
        private static final long serialVersionUID = 1L;
    }

    /**
     * 配置参数说明
     */
    @Data
    public static class ConfigParam implements Serializable {
        /**
         * 参数名称
         */
        private String name;

        /**
         * 参数路径（如 env.GITHUB_TOKEN）
         */
        private String path;

        /**
         * 参数描述
         */
        private String description;

        /**
         * 是否必填
         */
        private Boolean required;

        /**
         * 参数类型：string, path, token
         */
        private String type;

        /**
         * 默认值
         */
        private String defaultValue;

        /**
         * 占位符提示
         */
        private String placeholder;

        private static final long serialVersionUID = 1L;
    }

    private static final long serialVersionUID = 1L;
}
