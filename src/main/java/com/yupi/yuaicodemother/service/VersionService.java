package com.yupi.yuaicodemother.service;

import com.yupi.yuaicodemother.model.version.AppVersionMeta;
import com.yupi.yuaicodemother.model.version.AppVersionStore;

import java.util.List;

public interface VersionService {

    AppVersionStore getStore(String appId);

    List<AppVersionMeta> listVersions(String appId);

    AppVersionMeta publish(String appId, String versionName, String changelog, String deployUrl, String previewUrl, boolean markStable);

    AppVersionStore markStable(String appId, String versionId);

    AppVersionStore rollbackTo(String appId, String versionId);

    AppVersionMeta createDraft(String appId, String versionName, String changelog, String previewUrl, String author);

    AppVersionStore deleteVersion(String appId, String versionId);

    AppVersionStore setOnline(String appId, String versionId);

    AppVersionStore setOffline(String appId, String versionId);
}


