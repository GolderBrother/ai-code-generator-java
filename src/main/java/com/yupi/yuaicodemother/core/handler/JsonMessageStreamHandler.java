package com.yupi.yuaicodemother.core.handler;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.yupi.yuaicodemother.ai.model.message.*;
import com.yupi.yuaicodemother.ai.tools.BaseTool;
import com.yupi.yuaicodemother.ai.tools.ToolManager;
import com.yupi.yuaicodemother.model.entity.User;
import com.yupi.yuaicodemother.model.enums.ChatHistoryMessageTypeEnum;
import com.yupi.yuaicodemother.service.ChatHistoryService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.util.HashSet;
import java.util.Set;

/**
 * JSON 消息流处理器
 * 处理 VUE_PROJECT 类型的复杂流式响应，包含工具调用信息
 */
@Slf4j
@Component
public class JsonMessageStreamHandler {

    @Resource
    private ToolManager toolManager;

    /**
     * 处理 TokenStream（VUE_PROJECT）
     * 解析 JSON 消息并重组为完整的响应格式
     * 
     * 修复 LangChain4j 工具调用消息格式错误：
     * - 确保每个 tool_call 都有对应的响应
     * - 添加错误恢复机制
     * - 验证消息格式完整性
     *
     * @param originFlux         原始流
     * @param chatHistoryService 聊天历史服务
     * @param appId              应用ID
     * @param loginUser          登录用户
     * @return 处理后的流
     */
    public Flux<String> handle(Flux<String> originFlux,
                               ChatHistoryService chatHistoryService,
                               long appId, User loginUser) {
        // 收集数据用于生成后端记忆格式
        StringBuilder chatHistoryStringBuilder = new StringBuilder();
        // 用于跟踪已经见过的工具ID，判断是否是第一次调用
        Set<String> seenToolIds = new HashSet<>();
        return originFlux
                .onErrorContinue((throwable, obj) -> {
                    log.error("处理消息流时发生错误: {}, 对象: {}", throwable.getMessage(), obj, throwable);
                })
                .map(chunk -> {
                    // 解析每个 JSON 消息块
                    return handleJsonMessageChunk(chunk, chatHistoryStringBuilder, seenToolIds);
                })
                .filter(StrUtil::isNotEmpty) // 过滤空字串
                .doOnComplete(() -> {
                    try {
                        // 流式响应完成后，添加 AI 消息到对话历史
                        String aiResponse = chatHistoryStringBuilder.toString();
                        if (StrUtil.isNotBlank(aiResponse)) {
                            chatHistoryService.addChatMessage(appId, aiResponse, ChatHistoryMessageTypeEnum.AI.getValue(), loginUser.getId());
                        }
                    } catch (Exception e) {
                        log.error("保存AI响应到历史记录失败: {}", e.getMessage(), e);
                    }
                })
                .doOnError(error -> {
                    try {
                        // 如果AI回复失败，也要记录错误消息
                        String errorMessage = "AI回复失败: " + error.getMessage();
                        chatHistoryService.addChatMessage(appId, errorMessage, ChatHistoryMessageTypeEnum.AI.getValue(), loginUser.getId());
                        log.error("AI回复失败，appId: {}, error: {}", appId, error.getMessage(), error);
                    } catch (Exception e) {
                        log.error("保存错误消息失败: {}", e.getMessage(), e);
                    }
                });
    }

    /**
     * 解析并收集 TokenStream 数据
     */
    private String handleJsonMessageChunk(String chunk, StringBuilder chatHistoryStringBuilder, Set<String> seenToolIds) {
        try {
            // 解析 JSON
            StreamMessage streamMessage = JSONUtil.toBean(chunk, StreamMessage.class);
            StreamMessageTypeEnum typeEnum = StreamMessageTypeEnum.getEnumByValue(streamMessage.getType());
            
            if (typeEnum == null) {
                log.warn("未知的消息类型: {}", streamMessage.getType());
                return "";
            }
            
            switch (typeEnum) {
                case AI_RESPONSE -> {
                    AiResponseMessage aiMessage = JSONUtil.toBean(chunk, AiResponseMessage.class);
                    String data = aiMessage.getData();
                    if (StrUtil.isNotBlank(data)) {
                        // 直接拼接响应
                        chatHistoryStringBuilder.append(data);
                        return data;
                    }
                    return "";
                }
                case TOOL_REQUEST -> {
                    ToolRequestMessage toolRequestMessage = JSONUtil.toBean(chunk, ToolRequestMessage.class);
                    String toolId = toolRequestMessage.getId();
                    String toolName = toolRequestMessage.getName();
                    
                    // 验证工具调用参数
                    if (StrUtil.isBlank(toolId) || StrUtil.isBlank(toolName)) {
                        log.warn("工具调用参数不完整: toolId={}, toolName={}", toolId, toolName);
                        return "";
                    }
                    
                    // 检查是否是第一次看到这个工具 ID
                    if (!seenToolIds.contains(toolId)) {
                        // 第一次调用这个工具，记录 ID 并完整返回工具信息
                        seenToolIds.add(toolId);
                        // 根据工具名称获取工具实例
                        BaseTool tool = toolManager.getTool(toolName);
                        if (tool != null) {
                            // 返回格式化的工具调用信息
                            String formattedResponse = tool.generateToolRequestResponse();
                            // 同时保存格式化后的内容到聊天历史
                            chatHistoryStringBuilder.append(formattedResponse);
                            return formattedResponse;
                        } else {
                            log.warn("未找到工具: {}", toolName);
                            return "";
                        }
                    } else {
                        // 不是第一次调用这个工具，直接返回空
                        return "";
                    }
                }
                case TOOL_EXECUTED -> {
                    ToolExecutedMessage toolExecutedMessage = JSONUtil.toBean(chunk, ToolExecutedMessage.class);
                    String arguments = toolExecutedMessage.getArguments();
                    String toolName = toolExecutedMessage.getName();
                    
                    if (StrUtil.isBlank(toolName)) {
                        log.warn("工具执行消息缺少工具名称");
                        return "";
                    }
                    
                    try {
                        JSONObject jsonObject = JSONUtil.parseObj(arguments);
                        // 根据工具名称获取工具实例
                        BaseTool tool = toolManager.getTool(toolName);
                        if (tool != null) {
                            String result = tool.generateToolExecutedResult(jsonObject);
                            // 输出前端和要持久化的内容
                            String output = String.format("\n\n%s\n\n", result);
                            chatHistoryStringBuilder.append(output);
                            return output;
                        } else {
                            log.warn("未找到工具: {}", toolName);
                            return "";
                        }
                    } catch (Exception e) {
                        log.error("解析工具执行参数失败: {}, error: {}", arguments, e.getMessage());
                        return "";
                    }
                }
                default -> {
                    log.error("不支持的消息类型: {}", typeEnum);
                    return "";
                }
            }
        } catch (Exception e) {
            log.error("处理消息块失败: {}, error: {}", chunk, e.getMessage(), e);
            return "";
        }
    }
} 