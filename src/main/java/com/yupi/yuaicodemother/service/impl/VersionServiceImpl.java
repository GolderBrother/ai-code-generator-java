package com.yupi.yuaicodemother.service.impl;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.yupi.yuaicodemother.constant.AppConstant;
import com.yupi.yuaicodemother.exception.BusinessException;
import com.yupi.yuaicodemother.exception.ErrorCode;
import com.yupi.yuaicodemother.model.version.AppVersionMeta;
import com.yupi.yuaicodemother.model.version.AppVersionStore;
import com.yupi.yuaicodemother.service.VersionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class VersionServiceImpl implements VersionService {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private File getStoreFile(String appId) {
        String dir = AppConstant.CODE_DEPLOY_ROOT_DIR + File.separator + "_versions";
        FileUtil.mkdir(dir);
        return new File(dir, appId + ".json");
    }

    @Override
    public AppVersionStore getStore(String appId) {
        File file = getStoreFile(appId);
        if (!file.exists()) {
            AppVersionStore store = new AppVersionStore();
            store.setAppId(appId);
            persist(store);
            return store;
        }
        try {
            String json = FileUtil.readString(file, StandardCharsets.UTF_8);
            return OBJECT_MAPPER.readValue(json, AppVersionStore.class);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "读取版本元数据失败");
        }
    }

    private void persist(AppVersionStore store) {
        try {
            String json = OBJECT_MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(store);
            FileUtil.writeString(json, getStoreFile(store.getAppId()), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "写入版本元数据失败");
        }
    }

    @Override
    public List<AppVersionMeta> listVersions(String appId) {
        AppVersionStore store = getStore(appId);
        boolean changed = false;
        for (AppVersionMeta meta : store.getVersions()) {
            String url = meta.getDeployUrl();
            if (StrUtil.isNotBlank(url) && !url.contains("/versions/")) {
                String base = url.endsWith("/") ? url : (url + "/");
                meta.setDeployUrl(base + "versions/" + meta.getVersionId() + "/");
                changed = true;
            }
        }
        if (changed) {
            persist(store);
        }
        return store.getVersions().stream()
                .sorted(Comparator.comparingLong(AppVersionMeta::getVersionCode).reversed())
                .toList();
    }

    @Override
    public AppVersionMeta publish(String appId, String versionName, String changelog, String deployUrl, String previewUrl, boolean markStable) {
        AppVersionStore store = getStore(appId);
        long nextCode = store.getVersions().stream().mapToLong(AppVersionMeta::getVersionCode).max().orElse(0L) + 1;
        AppVersionMeta meta = new AppVersionMeta();
        meta.setVersionId(IdUtil.getSnowflakeNextIdStr());
        meta.setVersionCode(nextCode);
        meta.setVersionName(StrUtil.blankToDefault(versionName, "v" + nextCode));
        meta.setChangelog(StrUtil.nullToEmpty(changelog));
        // 为每个版本记录版本化的部署地址：/versions/{versionId}/
        String normalizedBase = StrUtil.nullToEmpty(deployUrl);
        if (!normalizedBase.endsWith("/")) {
            normalizedBase = normalizedBase + "/";
        }
        String versionedDeployUrl = normalizedBase + "versions/" + meta.getVersionId() + "/";
        meta.setDeployUrl(versionedDeployUrl);
        meta.setPreviewUrl(previewUrl);
        meta.setStatus("online");
        meta.setStable(markStable);
        meta.setCreatedTime(LocalDateTime.now());
        store.getVersions().add(meta);
        store.setCurrentVersionId(meta.getVersionId());
        if (markStable) {
            store.setLastStableVersionId(meta.getVersionId());
        }
        persist(store);

        // 尝试为该版本创建文件快照：从根部署目录复制到 versions/{versionId}
        try {
            String deployKey = extractDeployKeyFromUrl(deployUrl);
            if (StrUtil.isNotBlank(deployKey)) {
                File baseDir = new File(AppConstant.CODE_DEPLOY_ROOT_DIR + File.separator + deployKey);
                File versionDir = new File(baseDir, "versions" + File.separator + meta.getVersionId());
                FileUtil.mkdir(versionDir);
                File[] children = baseDir.listFiles();
                if (children != null) {
                    for (File child : children) {
                        if ("versions".equals(child.getName())) {
                            continue; // 跳过历史版本目录，避免递归复制
                        }
                        File target = new File(versionDir, child.getName());
                        if (child.isDirectory()) {
                            FileUtil.copyContent(child, target, true);
                        } else {
                            FileUtil.copy(child, target, true);
                        }
                    }
                }
            }
        } catch (Exception e) {
            // 不影响主流程，仅记录日志
            log.warn("创建版本快照失败 appId={}, versionId={}, err={}", appId, meta.getVersionId(), e.getMessage());
        }
        return meta;
    }

    @Override
    public AppVersionStore markStable(String appId, String versionId) {
        AppVersionStore store = getStore(appId);
        Optional<AppVersionMeta> target = store.getVersions().stream().filter(v -> v.getVersionId().equals(versionId)).findFirst();
        if (target.isEmpty()) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "版本不存在");
        }
        store.getVersions().forEach(v -> v.setStable(false));
        target.get().setStable(true);
        store.setLastStableVersionId(versionId);
        persist(store);
        return store;
    }

    @Override
    public AppVersionStore rollbackTo(String appId, String versionId) {
        AppVersionStore store = getStore(appId);
        boolean exists = store.getVersions().stream().anyMatch(v -> v.getVersionId().equals(versionId));
        if (!exists) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "版本不存在");
        }
        store.setCurrentVersionId(versionId);
        persist(store);
        return store;
    }

    @Override
    public AppVersionMeta createDraft(String appId, String versionName, String changelog, String previewUrl, String author) {
        AppVersionStore store = getStore(appId);
        long nextCode = store.getVersions().stream().mapToLong(AppVersionMeta::getVersionCode).max().orElse(0L) + 1;
        AppVersionMeta meta = new AppVersionMeta();
        meta.setVersionId(IdUtil.getSnowflakeNextIdStr());
        meta.setVersionCode(nextCode);
        meta.setVersionName(StrUtil.blankToDefault(versionName, "draft-" + nextCode));
        meta.setChangelog(StrUtil.nullToEmpty(changelog));
        meta.setPreviewUrl(previewUrl);
        meta.setStatus("draft");
        meta.setStable(false);
        meta.setAuthor(author);
        meta.setCreatedTime(LocalDateTime.now());
        store.getVersions().add(meta);
        persist(store);
        return meta;
    }

    @Override
    public AppVersionStore deleteVersion(String appId, String versionId) {
        AppVersionStore store = getStore(appId);
        store.setVersions(store.getVersions().stream().filter(v -> !v.getVersionId().equals(versionId)).toList());
        if (versionId.equals(store.getCurrentVersionId())) {
            store.setCurrentVersionId(null);
        }
        if (versionId.equals(store.getLastStableVersionId())) {
            store.setLastStableVersionId(null);
        }
        persist(store);
        return store;
    }

    @Override
    public AppVersionStore setOnline(String appId, String versionId) {
        AppVersionStore store = getStore(appId);
        Optional<AppVersionMeta> target = store.getVersions().stream().filter(v -> v.getVersionId().equals(versionId)).findFirst();
        if (target.isEmpty()) throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "版本不存在");
        target.get().setStatus("online");
        store.setCurrentVersionId(versionId);
        persist(store);
        return store;
    }

    @Override
    public AppVersionStore setOffline(String appId, String versionId) {
        AppVersionStore store = getStore(appId);
        Optional<AppVersionMeta> target = store.getVersions().stream().filter(v -> v.getVersionId().equals(versionId)).findFirst();
        if (target.isEmpty()) throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "版本不存在");
        target.get().setStatus("offline");
        if (versionId.equals(store.getCurrentVersionId())) {
            store.setCurrentVersionId(null);
        }
        persist(store);
        return store;
    }
    private String extractDeployKeyFromUrl(String deployUrl) {
        if (StrUtil.isBlank(deployUrl)) {
            return null;
        }
        try {
            // 形如 http://host:port/api/deploy/{deployKey}/...
            int idx = deployUrl.indexOf("/api/deploy/");
            if (idx < 0) return null;
            String rest = deployUrl.substring(idx + "/api/deploy/".length());
            int slash = rest.indexOf('/');
            if (slash < 0) return rest;
            return rest.substring(0, slash);
        } catch (Exception e) {
            return null;
        }
    }
}