package com.yupi.yuaicodemother.service.impl;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.yupi.yuaicodemother.constant.AppConstant;
import com.yupi.yuaicodemother.exception.BusinessException;
import com.yupi.yuaicodemother.exception.ErrorCode;
import com.yupi.yuaicodemother.exception.ImageProcessingException;
import com.yupi.yuaicodemother.exception.ThrowUtils;
import com.yupi.yuaicodemother.manager.CosManager;
import com.yupi.yuaicodemother.mapper.AppImageMapper;
import com.yupi.yuaicodemother.model.entity.App;
import com.yupi.yuaicodemother.model.entity.AppImage;
import com.yupi.yuaicodemother.model.entity.User;
import com.yupi.yuaicodemother.model.vo.ImageUploadVO;
import com.yupi.yuaicodemother.service.AppImageService;
import com.yupi.yuaicodemother.service.AppService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.Resource;
import java.io.File;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;


/**
 * 应用图片服务实现
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Service
@Slf4j
public class AppImageServiceImpl extends ServiceImpl<AppImageMapper, AppImage> implements AppImageService {

    @Resource
    private AppService appService;

    @Resource
    private CosManager cosManager;

    // 支持的图片格式
    private static final List<String> ALLOWED_IMAGE_TYPES = Arrays.asList(
            "image/jpeg", "image/jpg", "image/png", "image/gif", "image/webp", "image/bmp"
    );

    // 最大文件大小 10MB
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    @Override
    public ImageUploadVO uploadImage(MultipartFile file, Long appId, String description, User loginUser) {
        // 1. 参数校验
        ThrowUtils.throwIf(file == null || file.isEmpty(), ErrorCode.PARAMS_ERROR, "图片文件不能为空");
        ThrowUtils.throwIf(appId == null || appId < 0, ErrorCode.PARAMS_ERROR, "应用ID无效");
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);

        // 2. 验证应用是否存在且用户有权限
        // appId=0 表示临时上传（从首页上传图片，应用尚未创建），跳过应用验证
        if (appId > 0) {
            App app = this.getMapper().selectOneById(appId) == null ? appService.getById(appId) : appService.getById(appId);
            ThrowUtils.throwIf(app == null, ErrorCode.NOT_FOUND_ERROR, "应用不存在");
            ThrowUtils.throwIf(!app.getUserId().equals(loginUser.getId()), ErrorCode.NO_AUTH_ERROR, "无权限上传图片到该应用");
        }

        // 3. 验证文件类型和大小
        String contentType = file.getContentType();
        ThrowUtils.throwIf(!ALLOWED_IMAGE_TYPES.contains(contentType), ErrorCode.PARAMS_ERROR, "不支持的图片格式");
        ThrowUtils.throwIf(file.getSize() > MAX_FILE_SIZE, ErrorCode.PARAMS_ERROR, "图片文件大小不能超过10MB");

        // 4. 生成文件名和路径
        String originalFilename = file.getOriginalFilename();
        String fileExtension = FileUtil.extName(originalFilename);
        String fileName = IdUtil.randomUUID() + "." + fileExtension;
        
        // 创建应用图片目录
        String imageDir = AppConstant.CODE_OUTPUT_ROOT_DIR + File.separator + "images" + File.separator + appId;
        FileUtil.mkdir(imageDir);
        
        String filePath = imageDir + File.separator + fileName;

        try {
            // 5. 保存文件到本地目录
            File localFile = new File(filePath);
            file.transferTo(localFile);
            
            // 6. 尝试上传到 COS 并获取完整 URL（如果失败则降级到本地存储）
            String imageUrl;
            String cosKey = "images/" + appId + "/" + fileName;
            
            try {
                imageUrl = cosManager.uploadFile(cosKey, localFile);
                
                // URL 验证
                if (StrUtil.isBlank(imageUrl) || !imageUrl.startsWith("http")) {
                    log.warn("COS上传返回的URL无效，降级使用本地存储: {}", imageUrl);
                    imageUrl = null;
                }
                
                if (imageUrl != null) {
                    log.info("图片已上传到COS: {} -> {}", fileName, imageUrl);
                }
            } catch (Exception cosException) {
                log.warn("COS上传失败（可能是账户欠费或网络问题），降级使用本地存储: {}", cosException.getMessage());
                imageUrl = null;
            }
            
            // 如果 COS 上传失败，使用本地存储 URL
            if (imageUrl == null) {
                // 构建本地访问 URL（通过静态文件服务提供）
                imageUrl = "/api/app/image/" + appId + "/" + fileName;
                log.info("使用本地存储URL: {} -> {}", fileName, imageUrl);
            }

            // 7. 保存到数据库
            AppImage appImage = new AppImage();
            appImage.setAppId(appId);
            appImage.setUserId(loginUser.getId());
            appImage.setImageName(originalFilename);
            appImage.setImagePath(filePath);
            appImage.setImageUrl(imageUrl); // 使用完整的 COS URL
            appImage.setImageSize(file.getSize());
            appImage.setImageType(contentType);
            appImage.setDescription(description);
            appImage.setCreateTime(LocalDateTime.now());
            appImage.setUpdateTime(LocalDateTime.now());
            appImage.setIsDelete(0);

            boolean saved = this.save(appImage);
            ThrowUtils.throwIf(!saved, ErrorCode.OPERATION_ERROR, "保存图片信息失败");

            // 8. 构建返回结果
            ImageUploadVO result = new ImageUploadVO();
            result.setId(String.valueOf(appImage.getId()));
            result.setUrl(imageUrl); // 返回完整URL
            result.setName(originalFilename);
            result.setSize(file.getSize());
            result.setType(contentType);

            log.info("用户 {} 成功上传图片到应用 {}: {} (URL: {})", loginUser.getId(), appId, originalFilename, imageUrl);
            return result;

        } catch (ImageProcessingException e) {
            // 重新抛出图片处理异常
            FileUtil.del(filePath);
            throw e;
        } catch (Exception e) {
            log.error("图片上传失败", e);
            // 清理已创建的文件
            FileUtil.del(filePath);
            throw ImageProcessingException.uploadFailed(e.getMessage(), e);
        }
    }

    @Override
    public List<AppImage> getImagesByAppId(Long appId) {
        ThrowUtils.throwIf(appId == null || appId <= 0, ErrorCode.PARAMS_ERROR, "应用ID无效");
        
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where("app_id = ? and is_delete = 0", appId)
                .orderBy("create_time desc");
        
        return this.list(queryWrapper);
    }

    @Override
    public List<AppImage> getImagesByIds(List<Long> imageIds) {
        if (imageIds == null || imageIds.isEmpty()) {
            return List.of();
        }
        
        QueryWrapper queryWrapper = QueryWrapper.create()
                .where("is_delete = 0")
                .and("id in (" + imageIds.stream().map(id -> "?").reduce((a,b)->a+","+b).orElse("") + ")", imageIds.toArray());
        
        return this.list(queryWrapper);
    }

    @Override
    public boolean deleteImage(Long imageId, User loginUser) {
        ThrowUtils.throwIf(imageId == null || imageId <= 0, ErrorCode.PARAMS_ERROR, "图片ID无效");
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);

        // 查询图片信息
        AppImage appImage = this.getById(imageId);
        ThrowUtils.throwIf(appImage == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        ThrowUtils.throwIf(!appImage.getUserId().equals(loginUser.getId()), ErrorCode.NO_AUTH_ERROR, "无权限删除该图片");

        try {
            // 删除文件
            if (StrUtil.isNotBlank(appImage.getImagePath())) {
                FileUtil.del(appImage.getImagePath());
            }

            // 软删除数据库记录
            appImage.setIsDelete(1);
            appImage.setUpdateTime(LocalDateTime.now());
            boolean updated = this.updateById(appImage);

            log.info("用户 {} 删除图片: {}", loginUser.getId(), appImage.getImageName());
            return updated;

        } catch (Exception e) {
            log.error("删除图片失败", e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "删除图片失败: " + e.getMessage());
        }
    }
}