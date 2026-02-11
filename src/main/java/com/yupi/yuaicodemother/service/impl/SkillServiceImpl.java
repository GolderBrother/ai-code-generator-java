package com.yupi.yuaicodemother.service.impl;

import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.mybatisflex.core.query.QueryWrapper;
import com.yupi.yuaicodemother.mapper.UserSkillEnableMapper;
import com.yupi.yuaicodemother.model.dto.skill.SkillImportRequest;
import com.yupi.yuaicodemother.model.dto.skill.SkillSelectRequest;
import com.yupi.yuaicodemother.model.entity.UserSkillEnable;
import com.yupi.yuaicodemother.model.vo.SkillVO;
import com.yupi.yuaicodemother.service.SkillService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.springframework.beans.factory.annotation.Value;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Skill 服务实现
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Slf4j
@Service
public class SkillServiceImpl implements SkillService {

    private static final String GITHUB_API_BASE = "https://api.github.com";
    private static final String GITHUB_RAW_BASE = "https://raw.githubusercontent.com";
    private static final String SKILLS_REPO_OWNER = "anthropics";
    private static final String SKILLS_REPO_NAME = "skills";
    private static final String SKILLS_PATH = "skills";
    private static final String GITHUB_SKILL_URL_PREFIX = "https://github.com/anthropics/skills/tree/main/skills/";

    @Autowired
    private UserSkillEnableMapper userSkillEnableMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final RestTemplate restTemplate = new RestTemplate();
    
    @Value("${github.token:}")
    private String githubToken;

    /**
     * GitHub Skill 列表缓存（1小时过期）
     */
    private final Cache<String, List<SkillVO>> skillListCache = Caffeine.newBuilder()
            .expireAfterWrite(1, TimeUnit.HOURS)
            .maximumSize(10)
            .build();

    /**
     * GitHub Skill 内容缓存（1小时过期）
     */
    private final Cache<String, String> skillContentCache = Caffeine.newBuilder()
            .expireAfterWrite(1, TimeUnit.HOURS)
            .maximumSize(100)
            .build();

    private static final String CACHE_KEY_SKILL_LIST = "github_skill_list";

    @Override
    public List<SkillVO> listSkills(Long userId, String keyword) {
        // 1. 获取 GitHub 官方 Skill 列表（带缓存）
        List<SkillVO> githubSkills = getGitHubSkillList();
        
        // 2. 获取用户已选择的 Skill 名称集合
        Set<String> selectedSkillNames = getSelectedSkillNames(userId);
        
        // 3. 标记已选择状态
        List<SkillVO> result = new ArrayList<>();
        for (SkillVO skill : githubSkills) {
            SkillVO vo = SkillVO.builder()
                    .name(skill.getName())
                    .description(skill.getDescription())
                    .url(skill.getUrl())
                    .sourceType("GITHUB")
                    .selected(selectedSkillNames.contains(skill.getName()))
                    .iconLetter(getIconLetter(skill.getName()))
                    .category(skill.getCategory())
                    .build();
            result.add(vo);
        }
        
        // 4. 添加用户自定义的 Skill（如果有）
        List<UserSkillEnable> customSkills = getUserCustomSkills(userId);
        for (UserSkillEnable custom : customSkills) {
            // 检查是否已在 GitHub 列表中
            boolean exists = result.stream().anyMatch(s -> s.getName().equals(custom.getSkillName()));
            if (!exists) {
                SkillVO vo = SkillVO.builder()
                        .name(custom.getSkillName())
                        .description(custom.getSkillDescription())
                        .url(custom.getSkillUrl())
                        .sourceType("CUSTOM")
                        .selected(true)
                        .selectedTime(custom.getCreateTime())
                        .iconLetter(getIconLetter(custom.getSkillName()))
                        .build();
                result.add(vo);
            }
        }
        
        // 5. 关键词过滤
        if (StrUtil.isNotBlank(keyword)) {
            String lowerKeyword = keyword.toLowerCase();
            result = result.stream()
                    .filter(s -> s.getName().toLowerCase().contains(lowerKeyword) 
                            || (s.getDescription() != null && s.getDescription().toLowerCase().contains(lowerKeyword)))
                    .collect(Collectors.toList());
        }
        
        // 6. 按名称排序
        result.sort(Comparator.comparing(SkillVO::getName));
        
        return result;
    }

    @Override
    public List<SkillVO> listSelectedSkills(Long userId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(UserSkillEnable::getUserId).eq(userId)
                .and(UserSkillEnable::getEnabled).eq(1)
                .and(UserSkillEnable::getIsDelete).eq(0)
                .orderBy(UserSkillEnable::getCreateTime).desc();
        
        List<UserSkillEnable> selected = userSkillEnableMapper.selectListByQuery(queryWrapper);
        
        return selected.stream().map(s -> SkillVO.builder()
                .name(s.getSkillName())
                .description(s.getSkillDescription())
                .url(s.getSkillUrl())
                .sourceType(s.getSourceType())
                .selected(true)
                .selectedTime(s.getCreateTime())
                .iconLetter(getIconLetter(s.getSkillName()))
                .build()
        ).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public Boolean selectSkill(SkillSelectRequest request, Long userId) {
        String skillName = request.getSkillName();
        
        // 检查是否已经选择
        UserSkillEnable existing = userSkillEnableMapper.selectOneByQuery(QueryWrapper.create()
                .eq("user_id", userId)
                .eq("skill_name", skillName)
                .eq("is_delete", 0));
        
        if (existing != null) {
            // 如果已存在但被禁用，则重新启用
            if (existing.getEnabled() == 0) {
                existing.setEnabled(1);
                existing.setUpdateTime(LocalDateTime.now());
                userSkillEnableMapper.update(existing);
                log.info("Re-enabled Skill: {} for user: {}", skillName, userId);
            }
            return true;
        }
        
        // 新增选择记录
        UserSkillEnable entity = UserSkillEnable.builder()
                .userId(userId)
                .skillName(skillName)
                .skillDescription(request.getSkillDescription())
                .skillUrl(request.getSkillUrl() != null ? request.getSkillUrl() : GITHUB_SKILL_URL_PREFIX + skillName)
                .sourceType("GITHUB")
                .enabled(1)
                .createTime(LocalDateTime.now())
                .updateTime(LocalDateTime.now())
                .isDelete(0)
                .build();
        
        userSkillEnableMapper.insert(entity);
        log.info("Selected Skill: {} for user: {}", skillName, userId);
        return true;
    }

    @Override
    @Transactional
    public Boolean unselectSkill(String skillName, Long userId) {
        QueryWrapper queryWrapper = QueryWrapper.create()
                .eq("user_id", userId)
                .eq("skill_name", skillName)
                .eq("is_delete", 0);
        
        UserSkillEnable existing = userSkillEnableMapper.selectOneByQuery(queryWrapper);
        if (existing == null) {
            return false;
        }
        
        existing.setEnabled(0);
        existing.setUpdateTime(LocalDateTime.now());
        userSkillEnableMapper.update(existing);
        
        log.info("Unselected Skill: {} for user: {}", skillName, userId);
        return true;
    }

    @Override
    @Transactional
    public String importSkill(SkillImportRequest request, Long userId) {
        String skillName;
        String skillDescription;
        String skillContent;
        String skillUrl;
        
        if ("URL".equalsIgnoreCase(request.getImportType())) {
            // 从 URL 导入
            skillUrl = request.getUrl();
            if (StrUtil.isBlank(skillUrl)) {
                throw new IllegalArgumentException("URL 不能为空");
            }
            
            // 解析 GitHub URL 获取 Skill 名称
            skillName = parseSkillNameFromUrl(skillUrl);
            if (skillName == null && StrUtil.isNotBlank(request.getCustomName())) {
                skillName = request.getCustomName();
            }
            if (skillName == null) {
                throw new IllegalArgumentException("无法从 URL 解析 Skill 名称，请提供自定义名称");
            }
            
            // 获取 Skill 内容
            skillContent = fetchSkillContent(skillUrl);
            skillDescription = parseDescriptionFromContent(skillContent);
            if (StrUtil.isNotBlank(request.getCustomDescription())) {
                skillDescription = request.getCustomDescription();
            }
        } else {
            // 从内容导入
            skillContent = request.getContent();
            if (StrUtil.isBlank(skillContent)) {
                throw new IllegalArgumentException("Skill 内容不能为空");
            }
            
            skillName = parseNameFromContent(skillContent);
            if (skillName == null && StrUtil.isNotBlank(request.getCustomName())) {
                skillName = request.getCustomName();
            }
            if (skillName == null) {
                throw new IllegalArgumentException("无法解析 Skill 名称，请提供自定义名称");
            }
            
            skillDescription = parseDescriptionFromContent(skillContent);
            if (StrUtil.isNotBlank(request.getCustomDescription())) {
                skillDescription = request.getCustomDescription();
            }
            skillUrl = null;
        }
        
        // 检查是否已存在
        UserSkillEnable existing = userSkillEnableMapper.selectOneByQuery(QueryWrapper.create()
                .eq("user_id", userId)
                .eq("skill_name", skillName)
                .eq("is_delete", 0));
        
        if (existing != null) {
            // 更新现有记录
            existing.setSkillDescription(skillDescription);
            existing.setSkillContent(skillContent);
            existing.setSkillUrl(skillUrl);
            existing.setSourceType("CUSTOM");
            existing.setEnabled(1);
            existing.setUpdateTime(LocalDateTime.now());
            userSkillEnableMapper.update(existing);
            log.info("Updated imported Skill: {} for user: {}", skillName, userId);
        } else {
            // 新增记录
            UserSkillEnable entity = UserSkillEnable.builder()
                    .userId(userId)
                    .skillName(skillName)
                    .skillDescription(skillDescription)
                    .skillContent(skillContent)
                    .skillUrl(skillUrl)
                    .sourceType("CUSTOM")
                    .enabled(1)
                    .createTime(LocalDateTime.now())
                    .updateTime(LocalDateTime.now())
                    .isDelete(0)
                    .build();
            userSkillEnableMapper.insert(entity);
            log.info("Imported Skill: {} for user: {}", skillName, userId);
        }
        
        return skillName;
    }

    @Override
    public SkillVO getSkillDetail(String skillName, Long userId) {
        // 先从 GitHub 列表查找
        List<SkillVO> githubSkills = getGitHubSkillList();
        Optional<SkillVO> githubSkill = githubSkills.stream()
                .filter(s -> s.getName().equals(skillName))
                .findFirst();
        
        Set<String> selectedSkillNames = userId != null ? getSelectedSkillNames(userId) : Collections.emptySet();
        
        if (githubSkill.isPresent()) {
            SkillVO vo = githubSkill.get();
            vo.setSelected(selectedSkillNames.contains(skillName));
            vo.setIconLetter(getIconLetter(skillName));
            return vo;
        }
        
        // 从用户自定义中查找
        if (userId != null) {
            UserSkillEnable custom = userSkillEnableMapper.selectOneByQuery(QueryWrapper.create()
                    .eq("user_id", userId)
                    .eq("skill_name", skillName)
                    .eq("is_delete", 0));
            
            if (custom != null) {
                return SkillVO.builder()
                        .name(custom.getSkillName())
                        .description(custom.getSkillDescription())
                        .url(custom.getSkillUrl())
                        .sourceType(custom.getSourceType())
                        .selected(custom.getEnabled() == 1)
                        .selectedTime(custom.getCreateTime())
                        .iconLetter(getIconLetter(custom.getSkillName()))
                        .build();
            }
        }
        
        return null;
    }

    @Override
    public String getSkillContent(String skillName) {
        // 先从缓存获取
        String cacheKey = "content_" + skillName;
        String cached = skillContentCache.getIfPresent(cacheKey);
        if (cached != null) {
            return cached;
        }
        
        // 从 GitHub 获取
        String url = String.format("%s/%s/%s/main/%s/%s/SKILL.md", 
                GITHUB_RAW_BASE, SKILLS_REPO_OWNER, SKILLS_REPO_NAME, SKILLS_PATH, skillName);
        
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Accept", "text/plain");
            HttpEntity<String> entity = new HttpEntity<>(headers);
            
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            String content = response.getBody();
            
            if (content != null) {
                skillContentCache.put(cacheKey, content);
            }
            return content;
        } catch (Exception e) {
            log.error("Failed to fetch Skill content for: {}", skillName, e);
            return null;
        }
    }

    @Override
    public void refreshGitHubCache() {
        skillListCache.invalidateAll();
        skillContentCache.invalidateAll();
        log.info("GitHub Skill cache refreshed");
    }

    // ==================== 私有方法 ====================

    /**
     * 获取 GitHub Skill 列表（带缓存）
     */
    private List<SkillVO> getGitHubSkillList() {
        List<SkillVO> cached = skillListCache.getIfPresent(CACHE_KEY_SKILL_LIST);
        if (cached != null) {
            return cached;
        }
        
        List<SkillVO> skills = fetchGitHubSkillList();
        if (!skills.isEmpty()) {
            skillListCache.put(CACHE_KEY_SKILL_LIST, skills);
        }
        return skills;
    }

    /**
     * 从 GitHub API 获取 Skill 列表
     */
    private List<SkillVO> fetchGitHubSkillList() {
        String url = String.format("%s/repos/%s/%s/contents/%s", 
                GITHUB_API_BASE, SKILLS_REPO_OWNER, SKILLS_REPO_NAME, SKILLS_PATH);
        
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Accept", "application/vnd.github.v3+json");
            headers.set("User-Agent", "yu-ai-code-mother");
            // 添加 GitHub Token 以提高速率限制
            if (StrUtil.isNotBlank(githubToken)) {
                headers.set("Authorization", "token " + githubToken);
            }
            HttpEntity<String> entity = new HttpEntity<>(headers);
            
            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);
            String body = response.getBody();
            
            if (body == null) {
                log.warn("Empty response from GitHub API");
                return getDefaultSkillList();
            }
            
            JsonNode root = objectMapper.readTree(body);
            List<SkillVO> skills = new ArrayList<>();
            
            for (JsonNode node : root) {
                if ("dir".equals(node.get("type").asText())) {
                    String name = node.get("name").asText();
                    SkillVO vo = SkillVO.builder()
                            .name(name)
                            .description(getSkillDescription(name))
                            .url(GITHUB_SKILL_URL_PREFIX + name)
                            .sourceType("GITHUB")
                            .iconLetter(getIconLetter(name))
                            .build();
                    skills.add(vo);
                }
            }
            
            log.info("Fetched {} skills from GitHub", skills.size());
            return skills;
        } catch (org.springframework.web.client.HttpClientErrorException.Forbidden e) {
            // GitHub API 限制错误
            log.warn("GitHub API rate limit exceeded (403 Forbidden). Using cached/default skills.");
            return getDefaultSkillList();
        } catch (Exception e) {
            log.error("Failed to fetch GitHub skill list", e);
            return getDefaultSkillList();
        }
    }

    /**
     * 获取 Skill 描述（从 SKILL.md 解析）
     */
    private String getSkillDescription(String skillName) {
        try {
            String content = getSkillContent(skillName);
            if (content != null) {
                return parseDescriptionFromContent(content);
            }
        } catch (Exception e) {
            log.warn("Failed to get description for skill: {}", skillName);
        }
        return "A skill from anthropics/skills repository";
    }

    /**
     * 从 SKILL.md 内容解析描述
     */
    private String parseDescriptionFromContent(String content) {
        if (StrUtil.isBlank(content)) {
            return null;
        }
        
        // 解析 YAML frontmatter 中的 description
        Pattern pattern = Pattern.compile("---\\s*\\n(.*?)\\n---", Pattern.DOTALL);
        Matcher matcher = pattern.matcher(content);
        
        if (matcher.find()) {
            String frontmatter = matcher.group(1);
            Pattern descPattern = Pattern.compile("description:\\s*[\"']?(.+?)[\"']?\\s*(?:\\n|$)");
            Matcher descMatcher = descPattern.matcher(frontmatter);
            if (descMatcher.find()) {
                return descMatcher.group(1).trim();
            }
        }
        
        // 如果没有 frontmatter，尝试获取第一个非标题段落
        String[] lines = content.split("\\n");
        for (String line : lines) {
            line = line.trim();
            if (!line.isEmpty() && !line.startsWith("#") && !line.startsWith("---")) {
                return line.length() > 200 ? line.substring(0, 200) + "..." : line;
            }
        }
        
        return null;
    }

    /**
     * 从 SKILL.md 内容解析名称
     */
    private String parseNameFromContent(String content) {
        if (StrUtil.isBlank(content)) {
            return null;
        }
        
        // 解析 YAML frontmatter 中的 name
        Pattern pattern = Pattern.compile("---\\s*\\n(.*?)\\n---", Pattern.DOTALL);
        Matcher matcher = pattern.matcher(content);
        
        if (matcher.find()) {
            String frontmatter = matcher.group(1);
            Pattern namePattern = Pattern.compile("name:\\s*[\"']?(.+?)[\"']?\\s*(?:\\n|$)");
            Matcher nameMatcher = namePattern.matcher(frontmatter);
            if (nameMatcher.find()) {
                return nameMatcher.group(1).trim();
            }
        }
        
        return null;
    }

    /**
     * 从 URL 解析 Skill 名称
     */
    private String parseSkillNameFromUrl(String url) {
        // 匹配 GitHub URL: https://github.com/anthropics/skills/tree/main/skills/xxx
        Pattern pattern = Pattern.compile("/skills/tree/main/skills/([^/]+)");
        Matcher matcher = pattern.matcher(url);
        if (matcher.find()) {
            return matcher.group(1);
        }
        
        // 匹配 raw URL: https://raw.githubusercontent.com/anthropics/skills/main/skills/xxx/SKILL.md
        Pattern rawPattern = Pattern.compile("/skills/main/skills/([^/]+)");
        Matcher rawMatcher = rawPattern.matcher(url);
        if (rawMatcher.find()) {
            return rawMatcher.group(1);
        }
        
        return null;
    }

    /**
     * 从 URL 获取 Skill 内容
     */
    private String fetchSkillContent(String url) {
        // 转换为 raw URL
        String rawUrl = url;
        if (url.contains("github.com") && url.contains("/tree/")) {
            rawUrl = url.replace("github.com", "raw.githubusercontent.com")
                    .replace("/tree/", "/");
            if (!rawUrl.endsWith("/SKILL.md")) {
                rawUrl = rawUrl + "/SKILL.md";
            }
        }
        
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("Accept", "text/plain");
            HttpEntity<String> entity = new HttpEntity<>(headers);
            
            ResponseEntity<String> response = restTemplate.exchange(rawUrl, HttpMethod.GET, entity, String.class);
            return response.getBody();
        } catch (Exception e) {
            log.error("Failed to fetch Skill content from: {}", url, e);
            throw new RuntimeException("无法获取 Skill 内容: " + e.getMessage());
        }
    }

    /**
     * 获取用户已选择的 Skill 名称集合
     */
    private Set<String> getSelectedSkillNames(Long userId) {
        if (userId == null) {
            return Collections.emptySet();
        }
        
        QueryWrapper queryWrapper = QueryWrapper.create()
                .select(UserSkillEnable::getSkillName)
                .where(UserSkillEnable::getUserId).eq(userId)
                .and(UserSkillEnable::getEnabled).eq(1)
                .and(UserSkillEnable::getIsDelete).eq(0);
        
        List<UserSkillEnable> selected = userSkillEnableMapper.selectListByQuery(queryWrapper);
        return selected.stream()
                .map(UserSkillEnable::getSkillName)
                .collect(Collectors.toSet());
    }

    /**
     * 获取用户自定义的 Skill
     */
    private List<UserSkillEnable> getUserCustomSkills(Long userId) {
        if (userId == null) {
            return Collections.emptyList();
        }
        
        return userSkillEnableMapper.selectListByQuery(QueryWrapper.create()
                .where(UserSkillEnable::getUserId).eq(userId)
                .and(UserSkillEnable::getSourceType).eq("CUSTOM")
                .and(UserSkillEnable::getEnabled).eq(1)
                .and(UserSkillEnable::getIsDelete).eq(0));
    }

    /**
     * 获取 Skill 图标首字母
     */
    private String getIconLetter(String skillName) {
        if (StrUtil.isBlank(skillName)) {
            return "S";
        }
        return skillName.substring(0, 1).toUpperCase();
    }

    /**
     * 获取默认 Skill 列表（当 GitHub API 不可用时）
     */
    private List<SkillVO> getDefaultSkillList() {
        List<SkillVO> defaultSkills = new ArrayList<>();
        
        String[] skillNames = {
                "algorithmic-art", "brand-guidelines", "canvas-design", "doc-coauthoring",
                "docx", "frontend-design", "internal-comms", "mcp-builder",
                "pdf", "pptx", "skill-creator", "slack-gif-creator",
                "theme-factory", "web-artifacts-builder", "webapp-testing", "xlsx"
        };
        
        Map<String, String> descriptions = Map.ofEntries(
                Map.entry("algorithmic-art", "Create algorithmic art and generative designs"),
                Map.entry("brand-guidelines", "Create and manage brand guidelines"),
                Map.entry("canvas-design", "Design on HTML canvas with creative tools"),
                Map.entry("doc-coauthoring", "Collaborate on document creation and editing"),
                Map.entry("docx", "Create and edit Word documents"),
                Map.entry("frontend-design", "Design frontend interfaces and components"),
                Map.entry("internal-comms", "Internal communications and messaging tools"),
                Map.entry("mcp-builder", "Build MCP servers and integrations"),
                Map.entry("pdf", "Create and manipulate PDF documents"),
                Map.entry("pptx", "Create PowerPoint presentations"),
                Map.entry("skill-creator", "Create new skills for Claude"),
                Map.entry("slack-gif-creator", "Create GIFs for Slack"),
                Map.entry("theme-factory", "Create and customize themes"),
                Map.entry("web-artifacts-builder", "Build web artifacts and components"),
                Map.entry("webapp-testing", "Test web applications"),
                Map.entry("xlsx", "Create and edit Excel spreadsheets")
        );
        
        for (String name : skillNames) {
            defaultSkills.add(SkillVO.builder()
                    .name(name)
                    .description(descriptions.getOrDefault(name, "A skill from anthropics/skills repository"))
                    .url(GITHUB_SKILL_URL_PREFIX + name)
                    .sourceType("GITHUB")
                    .iconLetter(getIconLetter(name))
                    .build());
        }
        
        return defaultSkills;
    }

    @Override
    public List<UserSkillEnable> getEnabledSkillsByUserId(Long userId) {
        if (userId == null) {
            return Collections.emptyList();
        }
        
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where(UserSkillEnable::getUserId).eq(userId)
                .and(UserSkillEnable::getEnabled).eq(1)
                .and(UserSkillEnable::getIsDelete).eq(0)
                .orderBy(UserSkillEnable::getCreateTime).desc();
        
        return userSkillEnableMapper.selectListByQuery(queryWrapper);
    }
}
