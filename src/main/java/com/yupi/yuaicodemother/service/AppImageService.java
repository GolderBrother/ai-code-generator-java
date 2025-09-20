package com.yupi.yuaicodemother.service;

import com.mybatisflex.core.service.IService;
import com.yupi.yuaicodemother.model.entity.AppImage;
import com.yupi.yuaicodemother.model.entity.User;
import com.yupi.yuaicodemother.model.vo.ImageUploadVO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 应用图片服务
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
public interface AppImageService extends IService<AppImage> {

    /**
     * 上传图片
     *
     * @param file 图片文件
     * @param appId 应用ID
     * @param description 图片描述
     * @param loginUser 登录用户
     * @return 图片信息
     */
    ImageUploadVO uploadImage(MultipartFile file, Long appId, String description, User loginUser);

    /**
     * 根据应用ID获取图片列表
     *
     * @param appId 应用ID
     * @return 图片列表
     */
    List<AppImage> getImagesByAppId(Long appId);

    /**
     * 根据图片ID列表获取图片
     *
     * @param imageIds 图片ID列表
     * @return 图片列表
     */
    List<AppImage> getImagesByIds(List<Long> imageIds);

    /**
     * 删除图片
     *
     * @param imageId 图片ID
     * @param loginUser 登录用户
     * @return 是否成功
     */
    boolean deleteImage(Long imageId, User loginUser);
}