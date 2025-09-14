package com.yupi.yuaicodemother.config;

import com.yupi.yuaicodemother.ai.tools.ProjectStateManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * 项目状态清理配置
 * 定期清理过期的项目状态
 */
@Slf4j
@Configuration
@EnableScheduling
public class ProjectStateCleanupConfig {

    @Autowired
    private ProjectStateManager projectStateManager;

    /**
     * 每小时清理一次过期项目状态
     */
    @Scheduled(fixedRate = 3600000) // 1小时 = 3600000毫秒
    public void cleanupExpiredProjects() {
        try {
            log.debug("开始清理过期项目状态");
            projectStateManager.cleanupExpiredProjects();
            log.debug("完成清理过期项目状态");
        } catch (Exception e) {
            log.error("清理过期项目状态时发生异常", e);
        }
    }
}