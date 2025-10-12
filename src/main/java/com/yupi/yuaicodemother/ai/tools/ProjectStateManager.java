package com.yupi.yuaicodemother.ai.tools;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.Set;
import java.util.HashSet;
import java.util.Collections;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * 项目状态管理器 - 防止循环生成
 */
@Slf4j
@Component
public class ProjectStateManager {
    
    // 每个项目的文件生成记录
    private final ConcurrentMap<Long, ProjectState> projectStates = new ConcurrentHashMap<>();
    
    // 最大文件生成数量限制
    private static final int MAX_FILES_PER_PROJECT = 30;
    
    // 最大工具调用次数限制 - 降低到20次防止死循环
    private static final int MAX_TOOL_CALLS_PER_PROJECT = 20;
    
    // 项目生成超时时间（分钟） - 降低到10分钟防止长时间占用
    private static final long PROJECT_TIMEOUT_MINUTES = 10;
    
    /**
     * 检查是否可以继续生成文件
     */
    public boolean canContinueGeneration(Long appId) {
        ProjectState state = getOrCreateProjectState(appId);
        
        // 检查超时
        if (isProjectTimedOut(state)) {
            log.warn("项目 {} 生成超时，停止生成", appId);
            return false;
        }
        
        // 检查文件数量限制
        if (state.getGeneratedFiles().size() >= MAX_FILES_PER_PROJECT) {
            log.warn("项目 {} 已达到最大文件数量限制 {}", appId, MAX_FILES_PER_PROJECT);
            return false;
        }
        
        // 检查工具调用次数限制
        if (state.getToolCallCount().get() >= MAX_TOOL_CALLS_PER_PROJECT) {
            log.warn("项目 {} 已达到最大工具调用次数限制 {}", appId, MAX_TOOL_CALLS_PER_PROJECT);
            return false;
        }
        
        // 检查是否已完成
        if (state.isCompleted()) {
            log.warn("项目 {} 已完成，停止生成", appId);
            return false;
        }
        
        return true;
    }
    
    /**
     * 检查文件是否已经生成过
     */
    public boolean isFileAlreadyGenerated(Long appId, String filePath) {
        ProjectState state = getOrCreateProjectState(appId);
        return state.getGeneratedFiles().contains(filePath);
    }
    
    /**
     * 记录文件生成
     */
    public void recordFileGeneration(Long appId, String filePath) {
        ProjectState state = getOrCreateProjectState(appId);
        state.getGeneratedFiles().add(filePath);
        state.getToolCallCount().incrementAndGet();
        state.setLastActivityTime(LocalDateTime.now());
        
        log.info("项目 {} 记录文件生成: {}，当前文件数: {}, 工具调用数: {}", 
                 appId, filePath, state.getGeneratedFiles().size(), state.getToolCallCount().get());
    }
    
    /**
     * 记录工具调用
     */
    public void recordToolCall(Long appId) {
        ProjectState state = getOrCreateProjectState(appId);
        state.getToolCallCount().incrementAndGet();
        state.setLastActivityTime(LocalDateTime.now());
    }
    
    public boolean isTemplateInitialized(Long appId) {
        ProjectState state = getOrCreateProjectState(appId);
        return state.isTemplateInitialized();
    }
    
    public void setTemplateInitialized(Long appId, boolean initialized) {
        ProjectState state = getOrCreateProjectState(appId);
        state.setTemplateInitialized(initialized);
        state.setLastActivityTime(LocalDateTime.now());
    }
    
    /**
     * 标记项目完成
     */
    public void markProjectComplete(Long appId) {
        ProjectState state = getOrCreateProjectState(appId);
        state.setCompleted(true);
        state.setCompletionTime(LocalDateTime.now());
        log.info("项目 {} 标记为完成，共生成 {} 个文件，调用 {} 次工具", 
                 appId, state.getGeneratedFiles().size(), state.getToolCallCount().get());
    }
    
    /**
     * 检查项目是否已完成
     */
    public boolean isProjectComplete(Long appId) {
        ProjectState state = projectStates.get(appId);
        return state != null && state.isCompleted();
    }
    
    /**
     * 获取项目统计信息
     */
    public String getProjectStats(Long appId) {
        ProjectState state = projectStates.get(appId);
        if (state == null) {
            return "项目状态未找到";
        }
        
        return String.format("项目 %d 统计: 文件数 %d/%d, 工具调用 %d/%d, 模板初始化: %s, 状态: %s", 
                           appId, 
                           state.getGeneratedFiles().size(), MAX_FILES_PER_PROJECT,
                           state.getToolCallCount().get(), MAX_TOOL_CALLS_PER_PROJECT,
                           state.isTemplateInitialized() ? "是" : "否",
                           state.isCompleted() ? "已完成" : "进行中");
    }
    
    /**
     * 重置项目状态（用于重新开始生成）
     */
    public void resetProjectState(Long appId) {
        projectStates.remove(appId);
        log.info("重置项目 {} 的状态", appId);
    }
    
    /**
     * 清理过期的项目状态
     */
    public void cleanupExpiredProjects() {
        LocalDateTime now = LocalDateTime.now();
        projectStates.entrySet().removeIf(entry -> {
            ProjectState state = entry.getValue();
            boolean expired = ChronoUnit.HOURS.between(state.getStartTime(), now) > 24;
            if (expired) {
                log.info("清理过期项目状态: {}", entry.getKey());
            }
            return expired;
        });
    }
    
    private ProjectState getOrCreateProjectState(Long appId) {
        return projectStates.computeIfAbsent(appId, id -> {
            log.info("创建新的项目状态: {}", id);
            return new ProjectState();
        });
    }
    
    private boolean isProjectTimedOut(ProjectState state) {
        return ChronoUnit.MINUTES.between(state.getLastActivityTime(), LocalDateTime.now()) > PROJECT_TIMEOUT_MINUTES;
    }
    
    /**
     * 项目状态内部类
     */
    private static class ProjectState {
        private final Set<String> generatedFiles = Collections.synchronizedSet(new HashSet<>());
        private final AtomicInteger toolCallCount = new AtomicInteger(0);
        private final LocalDateTime startTime = LocalDateTime.now();
        private volatile LocalDateTime lastActivityTime = LocalDateTime.now();
        private volatile boolean completed = false;
        private volatile boolean templateInitialized = false;
        private volatile LocalDateTime completionTime;
        
        public Set<String> getGeneratedFiles() {
            return generatedFiles;
        }
        
        public AtomicInteger getToolCallCount() {
            return toolCallCount;
        }
        
        public LocalDateTime getStartTime() {
            return startTime;
        }
        
        public LocalDateTime getLastActivityTime() {
            return lastActivityTime;
        }
        
        public void setLastActivityTime(LocalDateTime lastActivityTime) {
            this.lastActivityTime = lastActivityTime;
        }
        
        public boolean isCompleted() {
            return completed;
        }
        
        public void setCompleted(boolean completed) {
            this.completed = completed;
        }
        
        public LocalDateTime getCompletionTime() {
            return completionTime;
        }
        
        public void setCompletionTime(LocalDateTime completionTime) {
            this.completionTime = completionTime;
        }
        
        public boolean isTemplateInitialized() {
            return templateInitialized;
        }
        
        public void setTemplateInitialized(boolean templateInitialized) {
            this.templateInitialized = templateInitialized;
        }
    }
}