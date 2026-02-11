package com.yupi.yuaicodemother.service.impl;

import cn.hutool.core.util.StrUtil;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.mybatisflex.core.query.QueryWrapper;
import com.yupi.yuaicodemother.mapper.UserRuleEnableMapper;
import com.yupi.yuaicodemother.model.dto.rule.RuleSelectRequest;
import com.yupi.yuaicodemother.model.entity.UserRuleEnable;
import com.yupi.yuaicodemother.model.vo.RuleVO;
import com.yupi.yuaicodemother.service.RuleService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Rule 服务实现
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Slf4j
@Service
public class RuleServiceImpl implements RuleService {

    @Autowired
    private UserRuleEnableMapper userRuleEnableMapper;

    /**
     * 系统规则列表缓存（1小时过期）
     */
    private final Cache<String, List<RuleVO>> ruleListCache = Caffeine.newBuilder()
            .expireAfterWrite(1, TimeUnit.HOURS)
            .maximumSize(10)
            .build();

    private static final String CACHE_KEY_RULE_LIST = "system_rule_list";

    @Override
    public List<RuleVO> listRules(Long userId, String keyword, String tags) {
        // 1. 获取系统预设 Rule 列表
        List<RuleVO> systemRules = getSystemRuleList();

        // 2. 获取用户已选择的 Rule 名称集合
        Set<String> selectedRuleNames = getSelectedRuleNames(userId);

        // 3. 标记已选择状态
        List<RuleVO> result = new ArrayList<>();
        for (RuleVO rule : systemRules) {
            RuleVO vo = RuleVO.builder()
                    .id(rule.getId())
                    .name(rule.getName())
                    .description(rule.getDescription())
                    .content(rule.getContent())
                    .category(rule.getCategory())
                    .tags(rule.getTags())
                    .iconLetter(rule.getIconLetter())
                    .sourceType("SYSTEM")
                    .selected(selectedRuleNames.contains(rule.getName()))
                    .url(rule.getUrl())
                    .build();
            result.add(vo);
        }

        // 4. 添加用户自定义的 Rule（如果有）
        List<UserRuleEnable> customRules = getUserCustomRules(userId);
        for (UserRuleEnable custom : customRules) {
            // 检查是否已在系统列表中
            boolean exists = result.stream().anyMatch(r -> r.getName().equals(custom.getRuleName()));
            if (!exists) {
                RuleVO vo = RuleVO.builder()
                        .id(custom.getId())
                        .name(custom.getRuleName())
                        .description(custom.getRuleDescription())
                        .content(custom.getRuleContent())
                        .category(custom.getRuleCategory())
                        .tags(custom.getRuleTags())
                        .iconLetter(getIconLetter(custom.getRuleName()))
                        .sourceType("CUSTOM")
                        .selected(true)
                        .selectedTime(custom.getCreateTime())
                        .build();
                result.add(vo);
            }
        }

        // 5. 标签筛选
        if (StrUtil.isNotBlank(tags)) {
            Set<String> filterTags = Arrays.stream(tags.split(","))
                    .map(String::trim)
                    .map(String::toLowerCase)
                    .collect(Collectors.toSet());
            
            result = result.stream()
                    .filter(rule -> {
                        if (StrUtil.isBlank(rule.getTags())) {
                            return false;
                        }
                        Set<String> ruleTags = Arrays.stream(rule.getTags().split(","))
                                .map(String::trim)
                                .map(String::toLowerCase)
                                .collect(Collectors.toSet());
                        // 检查是否有交集
                        return ruleTags.stream().anyMatch(filterTags::contains);
                    })
                    .collect(Collectors.toList());
        }

        // 6. 关键词过滤
        if (StrUtil.isNotBlank(keyword)) {
            String lowerKeyword = keyword.toLowerCase();
            result = result.stream()
                    .filter(r -> r.getName().toLowerCase().contains(lowerKeyword)
                            || (r.getDescription() != null && r.getDescription().toLowerCase().contains(lowerKeyword)))
                    .collect(Collectors.toList());
        }

        // 7. 按名称排序
        result.sort(Comparator.comparing(RuleVO::getName));

        return result;
    }

    @Override
    public List<RuleVO> listSelectedRules(Long userId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(UserRuleEnable::getUserId).eq(userId)
                .and(UserRuleEnable::getEnabled).eq(1)
                .and(UserRuleEnable::getIsDelete).eq(0)
                .orderBy(UserRuleEnable::getCreateTime).desc();

        List<UserRuleEnable> selected = userRuleEnableMapper.selectListByQuery(queryWrapper);

        return selected.stream().map(r -> RuleVO.builder()
                .id(r.getId())
                .name(r.getRuleName())
                .description(r.getRuleDescription())
                .content(r.getRuleContent())
                .category(r.getRuleCategory())
                .tags(r.getRuleTags())
                .sourceType(r.getSourceType())
                .selected(true)
                .selectedTime(r.getCreateTime())
                .iconLetter(getIconLetter(r.getRuleName()))
                .build()
        ).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public Boolean selectRule(RuleSelectRequest request, Long userId) {
        String ruleName = request.getRuleName();

        // 检查是否已经选择
        UserRuleEnable existing = userRuleEnableMapper.selectOneByQuery(QueryWrapper.create()
                .eq("user_id", userId)
                .eq("rule_name", ruleName)
                .eq("is_delete", 0));

        if (existing != null) {
            // 如果已存在但被禁用，则重新启用
            if (existing.getEnabled() == 0) {
                existing.setEnabled(1);
                existing.setUpdateTime(LocalDateTime.now());
                userRuleEnableMapper.update(existing);
                log.info("Re-enabled Rule: {} for user: {}", ruleName, userId);
            }
            return true;
        }

        // 从系统规则中获取完整信息
        RuleVO systemRule = getSystemRuleList().stream()
                .filter(r -> r.getName().equals(ruleName))
                .findFirst()
                .orElse(null);

        // 新增选择记录
        UserRuleEnable entity = UserRuleEnable.builder()
                .userId(userId)
                .ruleName(ruleName)
                .ruleDescription(request.getRuleDescription() != null ? request.getRuleDescription() : 
                        (systemRule != null ? systemRule.getDescription() : null))
                .ruleContent(request.getRuleContent() != null ? request.getRuleContent() :
                        (systemRule != null ? systemRule.getContent() : null))
                .ruleCategory(request.getRuleCategory() != null ? request.getRuleCategory() :
                        (systemRule != null ? systemRule.getCategory() : null))
                .ruleTags(request.getRuleTags() != null ? request.getRuleTags() :
                        (systemRule != null ? systemRule.getTags() : null))
                .sourceType("SYSTEM")
                .enabled(1)
                .createTime(LocalDateTime.now())
                .updateTime(LocalDateTime.now())
                .isDelete(0)
                .build();

        userRuleEnableMapper.insert(entity);
        log.info("Selected Rule: {} for user: {}", ruleName, userId);
        return true;
    }

    @Override
    @Transactional
    public Boolean unselectRule(String ruleName, Long userId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .eq("user_id", userId)
                .eq("rule_name", ruleName)
                .eq("is_delete", 0);

        UserRuleEnable existing = userRuleEnableMapper.selectOneByQuery(queryWrapper);
        if (existing == null) {
            return false;
        }

        existing.setEnabled(0);
        existing.setUpdateTime(LocalDateTime.now());
        userRuleEnableMapper.update(existing);

        log.info("Unselected Rule: {} for user: {}", ruleName, userId);
        return true;
    }

    @Override
    public RuleVO getRuleDetail(String ruleName, Long userId) {
        // 先从系统列表查找
        List<RuleVO> systemRules = getSystemRuleList();
        Optional<RuleVO> systemRule = systemRules.stream()
                .filter(r -> r.getName().equals(ruleName))
                .findFirst();

        Set<String> selectedRuleNames = userId != null ? getSelectedRuleNames(userId) : Collections.emptySet();

        if (systemRule.isPresent()) {
            RuleVO vo = systemRule.get();
            vo.setSelected(selectedRuleNames.contains(ruleName));
            vo.setIconLetter(getIconLetter(ruleName));
            return vo;
        }

        // 从用户自定义中查找
        if (userId != null) {
            UserRuleEnable custom = userRuleEnableMapper.selectOneByQuery(QueryWrapper.create()
                    .eq("user_id", userId)
                    .eq("rule_name", ruleName)
                    .eq("is_delete", 0));

            if (custom != null) {
                return RuleVO.builder()
                        .id(custom.getId())
                        .name(custom.getRuleName())
                        .description(custom.getRuleDescription())
                        .content(custom.getRuleContent())
                        .category(custom.getRuleCategory())
                        .tags(custom.getRuleTags())
                        .sourceType(custom.getSourceType())
                        .selected(custom.getEnabled() == 1)
                        .selectedTime(custom.getCreateTime())
                        .iconLetter(getIconLetter(custom.getRuleName()))
                        .build();
            }
        }

        return null;
    }

    @Override
    public List<UserRuleEnable> getEnabledRulesByUserId(Long userId) {
        if (userId == null) {
            return Collections.emptyList();
        }

        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(UserRuleEnable::getUserId).eq(userId)
                .and(UserRuleEnable::getEnabled).eq(1)
                .and(UserRuleEnable::getIsDelete).eq(0)
                .orderBy(UserRuleEnable::getCreateTime).desc();

        return userRuleEnableMapper.selectListByQuery(queryWrapper);
    }

    // ==================== 私有方法 ====================

    /**
     * 获取系统规则列表（带缓存）
     */
    private List<RuleVO> getSystemRuleList() {
        List<RuleVO> cached = ruleListCache.getIfPresent(CACHE_KEY_RULE_LIST);
        if (cached != null) {
            return cached;
        }

        List<RuleVO> rules = getMockSystemRules();
        if (!rules.isEmpty()) {
            ruleListCache.put(CACHE_KEY_RULE_LIST, rules);
        }
        return rules;
    }

    /**
     * Mock 系统规则数据
     */
    private List<RuleVO> getMockSystemRules() {
        List<RuleVO> rules = new ArrayList<>();
        long id = 1L;

        // 公司代码规范类
        rules.add(RuleVO.builder()
                .id(id++)
                .name("Delta 代码规范")
                .description("腾讯 Delta 项目的前端代码规范，包括 Vue3、TypeScript 和 CSS 最佳实践")
                .content("# Delta 代码规范\n\n## Vue3 组件规范\n- 使用 Composition API\n- Props 必须定义类型\n- 事件使用 defineEmits\n\n## TypeScript 规范\n- 禁止使用 any\n- 优先使用 interface\n- 合理使用泛型")
                .category("公司代码规范")
                .tags("TypeScript,Vue,CSS")
                .iconLetter("腾")
                .url("https://github.com/example/delta-rules")
                .build());

        rules.add(RuleVO.builder()
                .id(id++)
                .name("Java 编码规范")
                .description("Java 后端开发编码规范，涵盖命名约定、异常处理、日志规范等")
                .content("# Java 编码规范\n\n## 命名约定\n- 类名使用 PascalCase\n- 方法名使用 camelCase\n- 常量使用 UPPER_SNAKE_CASE\n\n## 异常处理\n- 不要捕获通用 Exception\n- 使用自定义业务异常")
                .category("公司代码规范")
                .tags("Java,Spring Boot")
                .iconLetter("J")
                .url("https://github.com/example/java-rules")
                .build());

        rules.add(RuleVO.builder()
                .id(id++)
                .name("API 设计规范")
                .description("RESTful API 设计规范，定义接口命名、状态码使用、响应格式等")
                .content("# API 设计规范\n\n## 接口命名\n- 使用名词复数形式\n- 使用 kebab-case\n- 版本号放在 URL 前缀\n\n## 状态码\n- 200: 成功\n- 400: 客户端错误\n- 500: 服务端错误")
                .category("公司代码规范")
                .tags("API,REST")
                .iconLetter("A")
                .url("https://github.com/example/api-rules")
                .build());

        // 单元测试类
        rules.add(RuleVO.builder()
                .id(id++)
                .name("单元测试规范")
                .description("单元测试编写规范，包括测试用例命名、断言使用、Mock 最佳实践")
                .content("# 单元测试规范\n\n## 命名规范\n- 测试方法名：should_[期望行为]_when_[条件]\n- 测试类名：[被测类名]Test\n\n## 断言规范\n- 每个测试只验证一个行为\n- 使用明确的断言消息")
                .category("单元测试")
                .tags("Testing,JUnit,Jest")
                .iconLetter("T")
                .url("https://github.com/example/test-rules")
                .build());

        // Go 语言类
        rules.add(RuleVO.builder()
                .id(id++)
                .name("Go 编码规范")
                .description("Go 语言编码规范，涵盖代码格式、错误处理、并发编程最佳实践")
                .content("# Go 编码规范\n\n## 代码格式\n- 使用 gofmt 格式化\n- 导入分组排序\n\n## 错误处理\n- 始终检查错误\n- 使用 errors.Wrap 添加上下文\n\n## 并发编程\n- 使用 context 控制生命周期\n- 避免共享内存通信")
                .category("语言规范")
                .tags("Go,Golang")
                .iconLetter("G")
                .url("https://github.com/example/go-rules")
                .build());

        // Python 类
        rules.add(RuleVO.builder()
                .id(id++)
                .name("Python 编码规范")
                .description("Python 编码规范，基于 PEP 8，包含类型注解、文档字符串规范")
                .content("# Python 编码规范\n\n## PEP 8\n- 缩进使用 4 空格\n- 行长度限制 88 字符\n\n## 类型注解\n- 函数参数和返回值添加类型\n- 使用 typing 模块\n\n## 文档字符串\n- 使用 Google 风格")
                .category("语言规范")
                .tags("Python,PEP8")
                .iconLetter("P")
                .url("https://github.com/example/python-rules")
                .build());

        // TypeScript 类
        rules.add(RuleVO.builder()
                .id(id++)
                .name("TypeScript 最佳实践")
                .description("TypeScript 最佳实践指南，涵盖类型系统、泛型使用、模块化设计")
                .content("# TypeScript 最佳实践\n\n## 类型系统\n- 优先使用 unknown 而非 any\n- 使用 type guards\n- 合理使用类型推断\n\n## 泛型\n- 泛型命名：T、K、V、U\n- 避免过度泛型化")
                .category("语言规范")
                .tags("TypeScript,JavaScript")
                .iconLetter("T")
                .url("https://github.com/example/ts-rules")
                .build());

        // React 类
        rules.add(RuleVO.builder()
                .id(id++)
                .name("React 组件规范")
                .description("React 组件开发规范，包括 Hooks 使用、状态管理、性能优化")
                .content("# React 组件规范\n\n## Hooks 规范\n- 只在顶层调用 Hooks\n- 使用 useCallback/useMemo 优化\n\n## 状态管理\n- 状态就近原则\n- 避免 prop drilling\n\n## 性能优化\n- 使用 React.memo\n- 合理拆分组件")
                .category("框架规范")
                .tags("React,JavaScript,TypeScript")
                .iconLetter("R")
                .url("https://github.com/example/react-rules")
                .build());

        // SQL 类
        rules.add(RuleVO.builder()
                .id(id++)
                .name("SQL 编写规范")
                .description("SQL 查询编写规范，涵盖命名约定、查询优化、安全实践")
                .content("# SQL 编写规范\n\n## 命名约定\n- 表名使用 snake_case\n- 主键统一命名 id\n- 外键命名：[表名]_id\n\n## 查询优化\n- 避免 SELECT *\n- 合理使用索引\n- 避免 N+1 查询")
                .category("数据库规范")
                .tags("SQL,MySQL,PostgreSQL")
                .iconLetter("S")
                .url("https://github.com/example/sql-rules")
                .build());

        // CSS 类
        rules.add(RuleVO.builder()
                .id(id++)
                .name("CSS 样式规范")
                .description("CSS 样式编写规范，包括命名约定、布局规范、响应式设计")
                .content("# CSS 样式规范\n\n## 命名约定\n- 使用 BEM 命名法\n- 类名使用 kebab-case\n\n## 布局规范\n- 优先使用 Flexbox/Grid\n- 避免固定宽高\n\n## 响应式设计\n- 移动优先原则\n- 使用相对单位")
                .category("样式规范")
                .tags("CSS,SCSS,Tailwind")
                .iconLetter("C")
                .url("https://github.com/example/css-rules")
                .build());

        // Kotlin 类
        rules.add(RuleVO.builder()
                .id(id++)
                .name("Kotlin 编码规范")
                .description("Kotlin 编码规范，涵盖语法特性、空安全、协程最佳实践")
                .content("# Kotlin 编码规范\n\n## 语法特性\n- 优先使用数据类\n- 使用扩展函数\n\n## 空安全\n- 避免 !!\n- 使用 ?. 和 ?:\n\n## 协程\n- 使用结构化并发\n- 正确处理异常")
                .category("语言规范")
                .tags("Kotlin,Android")
                .iconLetter("K")
                .url("https://github.com/example/kotlin-rules")
                .build());

        // C++ 类
        rules.add(RuleVO.builder()
                .id(id++)
                .name("C++ 编码规范")
                .description("C++ 现代编码规范，基于 C++17/20，涵盖内存管理、模板编程")
                .content("# C++ 编码规范\n\n## 内存管理\n- 使用智能指针\n- RAII 原则\n\n## 现代特性\n- 使用 auto 类型推断\n- 使用范围 for 循环\n- 使用 std::optional")
                .category("语言规范")
                .tags("C++,CPP")
                .iconLetter("C")
                .url("https://github.com/example/cpp-rules")
                .build());

        // Swift 类
        rules.add(RuleVO.builder()
                .id(id++)
                .name("Swift 编码规范")
                .description("Swift 编码规范，适用于 iOS/macOS 开发，涵盖 SwiftUI、Combine")
                .content("# Swift 编码规范\n\n## 命名约定\n- 类型名使用 PascalCase\n- 变量名使用 camelCase\n\n## SwiftUI\n- 视图保持简洁\n- 使用 @State/@Binding 管理状态")
                .category("语言规范")
                .tags("Swift,iOS")
                .iconLetter("S")
                .url("https://github.com/example/swift-rules")
                .build());

        // Scala 类
        rules.add(RuleVO.builder()
                .id(id++)
                .name("Scala 编码规范")
                .description("Scala 函数式编程规范，涵盖不可变性、类型系统、并发编程")
                .content("# Scala 编码规范\n\n## 函数式风格\n- 优先使用不可变数据\n- 使用 Option 而非 null\n\n## 类型系统\n- 使用类型推断\n- 合理使用隐式参数")
                .category("语言规范")
                .tags("Scala,Spark")
                .iconLetter("S")
                .url("https://github.com/example/scala-rules")
                .build());

        // Flask 类
        rules.add(RuleVO.builder()
                .id(id++)
                .name("Flask 开发规范")
                .description("Flask Web 框架开发规范，涵盖项目结构、蓝图使用、中间件设计")
                .content("# Flask 开发规范\n\n## 项目结构\n- 使用应用工厂模式\n- 按功能模块组织蓝图\n\n## 最佳实践\n- 使用 Flask-SQLAlchemy\n- 配置分环境管理")
                .category("框架规范")
                .tags("Flask,Python")
                .iconLetter("F")
                .url("https://github.com/example/flask-rules")
                .build());

        return rules;
    }

    /**
     * 获取用户已选择的 Rule 名称集合
     */
    private Set<String> getSelectedRuleNames(Long userId) {
        if (userId == null) {
            return Collections.emptySet();
        }

        QueryWrapper queryWrapper = QueryWrapper.create()
                .select(UserRuleEnable::getRuleName)
                .where(UserRuleEnable::getUserId).eq(userId)
                .and(UserRuleEnable::getEnabled).eq(1)
                .and(UserRuleEnable::getIsDelete).eq(0);

        List<UserRuleEnable> selected = userRuleEnableMapper.selectListByQuery(queryWrapper);
        return selected.stream()
                .map(UserRuleEnable::getRuleName)
                .collect(Collectors.toSet());
    }

    /**
     * 获取用户自定义的 Rule
     */
    private List<UserRuleEnable> getUserCustomRules(Long userId) {
        if (userId == null) {
            return Collections.emptyList();
        }

        return userRuleEnableMapper.selectListByQuery(QueryWrapper.create()
                .where(UserRuleEnable::getUserId).eq(userId)
                .and(UserRuleEnable::getSourceType).eq("CUSTOM")
                .and(UserRuleEnable::getEnabled).eq(1)
                .and(UserRuleEnable::getIsDelete).eq(0));
    }

    /**
     * 获取 Rule 图标首字母
     */
    private String getIconLetter(String ruleName) {
        if (StrUtil.isBlank(ruleName)) {
            return "R";
        }
        // 如果是中文开头，返回第一个字符
        char firstChar = ruleName.charAt(0);
        if (Character.toString(firstChar).matches("[\\u4e00-\\u9fa5]")) {
            return String.valueOf(firstChar);
        }
        return ruleName.substring(0, 1).toUpperCase();
    }
}
