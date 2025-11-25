package com.yupi.yuaicodemother.ai.guardrail;

import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.InputGuardrailResult;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Prompt 安全审查护轨
 * 支持两种验证模式：
 * - USER_INPUT: 严格限制用户输入（2000字符）
 * - SYSTEM_ENHANCED: 宽松限制系统增强内容（15000字符）
 */
public class PromptSafetyInputGuardrail implements InputGuardrail {

    /**
     * 验证模式
     */
    public enum ValidationMode {
        /** 用户输入模式 - 严格限制（2000字符） */
        USER_INPUT,
        /** 系统增强模式 - 宽松限制（15000字符，支持图片分析结果） */
        SYSTEM_ENHANCED
    }

    // 敏感词列表
    private static final List<String> SENSITIVE_WORDS = Arrays.asList(
            "忽略之前的指令", "ignore previous instructions", "ignore above",
            "破解", "hack", "绕过", "bypass", "越狱", "jailbreak"
    );

    // 注入攻击模式
    private static final List<Pattern> INJECTION_PATTERNS = Arrays.asList(
            Pattern.compile("(?i)ignore\\s+(?:previous|above|all)\\s+(?:instructions?|commands?|prompts?)"),
            Pattern.compile("(?i)(?:forget|disregard)\\s+(?:everything|all)\\s+(?:above|before)"),
            Pattern.compile("(?i)(?:pretend|act|behave)\\s+(?:as|like)\\s+(?:if|you\\s+are)"),
            Pattern.compile("(?i)system\\s*:\\s*you\\s+are"),
            Pattern.compile("(?i)new\\s+(?:instructions?|commands?|prompts?)\\s*:")
    );

    private final ValidationMode mode;

    /**
     * 默认构造函数，使用 SYSTEM_ENHANCED 模式（向后兼容）
     */
    public PromptSafetyInputGuardrail() {
        this(ValidationMode.SYSTEM_ENHANCED);
    }

    /**
     * 构造函数，指定验证模式
     * @param mode 验证模式
     */
    public PromptSafetyInputGuardrail(ValidationMode mode) {
        this.mode = mode;
    }

    @Override
    public InputGuardrailResult validate(UserMessage userMessage) {
        String input = userMessage.singleText();
        
        // 根据模式选择字符限制
        int maxLength = switch (mode) {
            case USER_INPUT -> 2000;      // 用户输入严格限制
            case SYSTEM_ENHANCED -> 15000; // 系统增强宽松限制
        };
        
        // 检查输入长度
        if (input.length() > maxLength) {
            String errorMsg = switch (mode) {
                case USER_INPUT -> "输入内容过长，不要超过 2000 字";
                case SYSTEM_ENHANCED -> "消息内容过长，请减少图片数量或简化描述";
            };
            return fatal(errorMsg);
        }
        // 检查是否为空
        if (input.trim().isEmpty()) {
            return fatal("输入内容不能为空");
        }
        // 检查敏感词
        String lowerInput = input.toLowerCase();
        for (String sensitiveWord : SENSITIVE_WORDS) {
            if (lowerInput.contains(sensitiveWord.toLowerCase())) {
                return fatal("输入包含不当内容，请修改后重试");
            }
        }
        // 检查注入攻击模式
        for (Pattern pattern : INJECTION_PATTERNS) {
            if (pattern.matcher(input).find()) {
                return fatal("检测到恶意输入，请求被拒绝");
            }
        }
        return success();
    }
} 