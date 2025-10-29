package com.yupi.yuaicodemother.service;

import com.yupi.yuaicodemother.model.enums.VueTemplateTypeEnum;

/**
 * Vue 模板服务接口
 */
public interface VueTemplateService {

    /**
     * 使用官方CLI创建Vue项目模板
     *
     * @param appId 应用ID
     * @param templateType 模板类型
     * @return 是否创建成功
     */
    boolean createVueProjectFromCli(Long appId, VueTemplateTypeEnum templateType);

    /**
     * 检查项目是否已存在模板
     *
     * @param appId 应用ID
     * @return 是否存在
     */
    boolean isTemplateExists(Long appId);

    /**
     * 获取项目根路径
     *
     * @param appId 应用ID
     * @return 项目路径
     */
    String getProjectPath(Long appId);

    /**
     * 构建Vue项目
     *
     * @param appId 应用ID
     * @return 是否构建成功
     */
    boolean buildVueProject(Long appId);
}