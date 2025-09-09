package com.yupi.yuaicodemother.controller;

import com.yupi.yuaicodemother.common.BaseResponse;
import com.yupi.yuaicodemother.common.ResultUtils;
import com.yupi.yuaicodemother.exception.ThrowUtils;
import com.yupi.yuaicodemother.exception.ErrorCode;
import com.yupi.yuaicodemother.model.version.AppVersionMeta;
import com.yupi.yuaicodemother.model.version.AppVersionStore;
import com.yupi.yuaicodemother.service.VersionService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/version")
public class VersionController {

    @Resource
    private VersionService versionService;

    @GetMapping("/list/{appId}")
    public BaseResponse<List<AppVersionMeta>> list(@PathVariable String appId) {
        ThrowUtils.throwIf(appId == null || appId.isEmpty(), ErrorCode.PARAMS_ERROR, "appId 为空");
        return ResultUtils.success(versionService.listVersions(appId));
    }

    @PostMapping("/publish/{appId}")
    public BaseResponse<AppVersionMeta> publish(@PathVariable String appId,
                                                @RequestParam(required = false) String versionName,
                                                @RequestParam(required = false) String changelog,
                                                @RequestParam String deployUrl,
                                                @RequestParam(required = false) String previewUrl,
                                                @RequestParam(defaultValue = "false") boolean markStable) {
        return ResultUtils.success(versionService.publish(appId, versionName, changelog, deployUrl, previewUrl, markStable));
    }

    @PostMapping("/markStable/{appId}/{versionId}")
    public BaseResponse<AppVersionStore> markStable(@PathVariable String appId, @PathVariable String versionId) {
        return ResultUtils.success(versionService.markStable(appId, versionId));
    }

    @PostMapping("/rollback/{appId}/{versionId}")
    public BaseResponse<AppVersionStore> rollback(@PathVariable String appId, @PathVariable String versionId) {
        return ResultUtils.success(versionService.rollbackTo(appId, versionId));
    }

    @PostMapping("/draft/{appId}")
    public BaseResponse<AppVersionMeta> draft(@PathVariable String appId,
                                              @RequestParam(required = false) String versionName,
                                              @RequestParam(required = false) String changelog,
                                              @RequestParam(required = false) String previewUrl,
                                              @RequestParam(required = false) String author) {
        return ResultUtils.success(versionService.createDraft(appId, versionName, changelog, previewUrl, author));
    }

    @PostMapping("/online/{appId}/{versionId}")
    public BaseResponse<AppVersionStore> setOnline(@PathVariable String appId, @PathVariable String versionId) {
        return ResultUtils.success(versionService.setOnline(appId, versionId));
    }

    @PostMapping("/offline/{appId}/{versionId}")
    public BaseResponse<AppVersionStore> setOffline(@PathVariable String appId, @PathVariable String versionId) {
        return ResultUtils.success(versionService.setOffline(appId, versionId));
    }

    @PostMapping("/delete/{appId}/{versionId}")
    public BaseResponse<AppVersionStore> delete(@PathVariable String appId, @PathVariable String versionId) {
        return ResultUtils.success(versionService.deleteVersion(appId, versionId));
    }
}


