package com.yupi.yuaicodemother.controller;

import com.mybatisflex.core.query.QueryWrapper;
import com.yupi.yuaicodemother.constant.AppConstant;
import com.yupi.yuaicodemother.model.entity.App;
import com.yupi.yuaicodemother.model.version.AppVersionStore;
import com.yupi.yuaicodemother.service.AppService;
import com.yupi.yuaicodemother.service.VersionService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.FileSystemResource;
// 注意：避免与 jakarta.annotation.Resource 冲突，不导入此类，使用全限定名
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.HandlerMapping;

import java.io.File;

/**
 * 部署应用访问控制器
 */
@RestController
@RequestMapping("/deploy")
public class DeployController {

    // 应用部署根目录
    private static final String DEPLOY_ROOT_DIR = AppConstant.CODE_DEPLOY_ROOT_DIR;

    @Resource
    private AppService appService;

    @Resource
    private VersionService versionService;

    /**
     * 提供部署应用的静态资源访问，支持别名：latest / stable / versions/{versionId}
     * 访问格式：http://localhost:8123/api/deploy/{deployKey}[/(latest|stable|versions/{versionId})/{file}]
     */
    @GetMapping("/{deployKey}/**")
    public ResponseEntity<org.springframework.core.io.Resource> serveDeployResource(
            @PathVariable String deployKey,
            HttpServletRequest request) {
        try {
            // 获取资源路径（以 deployKey 为分隔）
            String resourcePath = (String) request.getAttribute(HandlerMapping.PATH_WITHIN_HANDLER_MAPPING_ATTRIBUTE);
            resourcePath = resourcePath.substring(("/deploy/" + deployKey).length());
            
            // 如果是目录访问（不带斜杠），重定向到带斜杠的URL
            if (resourcePath.isEmpty()) {
                HttpHeaders headers = new HttpHeaders();
                headers.add("Location", request.getRequestURI() + "/");
                return new ResponseEntity<>(headers, HttpStatus.MOVED_PERMANENTLY);
            }
            
            // 默认返回 index.html
            if (resourcePath.equals("/")) {
                resourcePath = "/index.html";
            }

            String baseDir = DEPLOY_ROOT_DIR + "/" + deployKey;
            String subPath = resourcePath; // 以 '/' 开头

            // 查找 appId 获取元数据
            App app = appService.getOne(QueryWrapper.create().eq("deployKey", deployKey));
            String appId = app != null ? String.valueOf(app.getId()) : null;
            String targetVersionId = null;
            String relativeFilePath;

            if ("/latest".equals(subPath)) {
                // 兼容不带斜杠的 /latest -> /latest/
                subPath = "/latest/";
            } else if ("/stable".equals(subPath)) {
                subPath = "/stable/";
            }

            if (subPath.startsWith("/stable/")) {
                if (appId != null) {
                    AppVersionStore store = versionService.getStore(appId);
                    targetVersionId = store.getLastStableVersionId();
                }
                relativeFilePath = subPath.substring("/stable".length());
            } else if (subPath.startsWith("/latest/")) {
                if (appId != null) {
                    AppVersionStore store = versionService.getStore(appId);
                    targetVersionId = store.getCurrentVersionId();
                }
                relativeFilePath = subPath.substring("/latest".length());
            } else if (subPath.startsWith("/versions/")) {
                String rest = subPath.substring("/versions/".length());
                int slash = rest.indexOf('/');
                if (slash > 0) {
                    targetVersionId = rest.substring(0, slash);
                    relativeFilePath = rest.substring(slash);
                } else {
                    targetVersionId = rest;
                    relativeFilePath = "/index.html";
                }
            } else {
                // 未指定别名，使用 latest
                if (appId != null) {
                    AppVersionStore store = versionService.getStore(appId);
                    targetVersionId = store.getCurrentVersionId();
                }
                relativeFilePath = subPath;
            }

            // 若别名后的相对路径仍为根目录，回退到 index.html
            if ("/".equals(relativeFilePath)) {
                relativeFilePath = "/index.html";
            }

            String filePath;
            if (targetVersionId != null && !targetVersionId.isEmpty()) {
                filePath = baseDir + "/versions/" + targetVersionId + relativeFilePath;
            } else {
                // 无版本信息，兼容旧目录
                filePath = baseDir + relativeFilePath;
            }

            File file = new File(filePath);
            if (!file.exists()) {
                return ResponseEntity.notFound().build();
            }

            org.springframework.core.io.Resource resource = new FileSystemResource(file);
            return ResponseEntity.ok()
                    .header("Content-Type", getContentTypeWithCharset(filePath))
                    .body(resource);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * 根据文件扩展名返回带字符编码的 Content-Type
     */
    private String getContentTypeWithCharset(String filePath) {
        if (filePath.endsWith(".html")) return "text/html; charset=UTF-8";
        if (filePath.endsWith(".css")) return "text/css; charset=UTF-8";
        if (filePath.endsWith(".js")) return "application/javascript; charset=UTF-8";
        if (filePath.endsWith(".png")) return "image/png";
        if (filePath.endsWith(".jpg")) return "image/jpeg";
        return "application/octet-stream";
    }
}
