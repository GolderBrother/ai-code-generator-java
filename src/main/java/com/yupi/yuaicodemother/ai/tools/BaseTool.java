package com.yupi.yuaicodemother.ai.tools;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.yupi.yuaicodemother.ai.model.message.StreamMessageTypeEnum;
import com.yupi.yuaicodemother.ai.model.message.ToolMessage;

/**
 * 工具基类
 * 定义所有工具的通用接口
 */
public abstract class BaseTool {

    /**
     * 获取工具的英文名称（对应方法名）
     *
     * @return 工具英文名称
     */
    public abstract String getToolName();

    /**
     * 获取工具的中文显示名称
     *
     * @return 工具中文名称
     */
    public abstract String getDisplayName();

    /**
     * 获取工具对应的消息类型
     *
     * @return 消息类型枚举
     */
    public abstract StreamMessageTypeEnum getMessageType();

    /**
     * 生成工具请求时的返回值（显示给用户）
     *
     * @return 工具请求显示内容
     */
    public String generateToolRequestResponse() {
        return String.format("\n\n[选择工具] %s\n\n", getDisplayName());
    }

    /**
     * 生成工具执行结果格式（保存到数据库）
     *
     * @param arguments 工具执行参数
     * @return 格式化的工具执行结果
     */
    public abstract String generateToolExecutedResult(JSONObject arguments);

    /**
     * 生成结构化的工具消息（用于前端渲染）
     *
     * @param arguments 工具执行参数
     * @return JSON格式的工具消息
     */
    public String generateStructuredMessage(JSONObject arguments) {
        ToolMessage.ToolMessageData data = new ToolMessage.ToolMessageData();
        data.setToolName(getToolName());
        data.setDisplayName(getDisplayName());
        
        fillMessageData(data, arguments);
        
        ToolMessage message = ToolMessage.create(getMessageType(), data);
        return JSONUtil.toJsonStr(message);
    }

    /**
     * 填充消息数据（子类可重写以添加特定数据）
     *
     * @param data      消息数据对象
     * @param arguments 工具执行参数
     */
    protected void fillMessageData(ToolMessage.ToolMessageData data, JSONObject arguments) {
    }
} 