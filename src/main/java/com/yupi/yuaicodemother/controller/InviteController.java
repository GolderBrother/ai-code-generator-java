package com.yupi.yuaicodemother.controller;

import com.yupi.yuaicodemother.common.BaseResponse;
import com.yupi.yuaicodemother.common.ResultUtils;
import com.yupi.yuaicodemother.model.entity.InviteRecord;
import com.yupi.yuaicodemother.model.entity.User;
import com.yupi.yuaicodemother.service.InviteRecordService;
import com.yupi.yuaicodemother.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 邀请控制器
 *
 * @author James
 */
@Slf4j
@RestController
@RequestMapping("/invite")
public class InviteController {

    @Resource
    private InviteRecordService inviteRecordService;

    @Resource
    private UserService userService;

    /**
     * 获取用户的邀请码
     *
     * @param request HTTP请求
     * @return 邀请码
     */
    @GetMapping("/code")
    public BaseResponse<Map<String, String>> getInviteCode(HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        String inviteCode = inviteRecordService.getUserInviteCode(loginUser.getId());

        Map<String, String> result = new HashMap<>();
        result.put("inviteCode", inviteCode);
        result.put("inviteUrl", buildInviteUrl(request, inviteCode));

        return ResultUtils.success(result);
    }

    /**
     * 获取用户的邀请记录
     *
     * @param request HTTP请求
     * @return 邀请记录列表
     */
    @GetMapping("/records")
    public BaseResponse<List<InviteRecord>> getInviteRecords(HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        List<InviteRecord> records = inviteRecordService.getUserInviteRecords(loginUser.getId());
        return ResultUtils.success(records);
    }

    /**
     * 构建邀请链接
     */
    private String buildInviteUrl(HttpServletRequest request, String inviteCode) {
        String origin = request.getHeader("Origin");
        String baseUrl;

        if (origin != null && !origin.isEmpty()) {
            baseUrl = origin;
        } else {
            String scheme = request.getScheme();
            String host = request.getServerName();
            int port = request.getServerPort();

            if (port == 80 || port == 443) {
                baseUrl = String.format("%s://%s", scheme, host);
            } else {
                baseUrl = String.format("%s://%s:%d", scheme, host, port);
            }
        }

        if (!baseUrl.endsWith("/")) {
            baseUrl += "/";
        }

        return baseUrl + "user/register?inviteCode=" + inviteCode;
    }
}
