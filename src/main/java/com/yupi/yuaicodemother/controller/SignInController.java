package com.yupi.yuaicodemother.controller;

import com.yupi.yuaicodemother.common.BaseResponse;
import com.yupi.yuaicodemother.common.ResultUtils;
import com.yupi.yuaicodemother.model.entity.User;
import com.yupi.yuaicodemother.service.SignInRecordService;
import com.yupi.yuaicodemother.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 签到控制器
 *
 * @author James
 */
@Slf4j
@RestController
@RequestMapping("/signin")
public class SignInController {

    @Resource
    private SignInRecordService signInRecordService;

    @Resource
    private UserService userService;

    /**
     * 每日签到
     *
     * @param request HTTP请求
     * @return 签到结果
     */
    @PostMapping("/daily")
    public BaseResponse<Map<String, Object>> dailySignIn(HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        Map<String, Object> result = signInRecordService.dailySignIn(loginUser.getId());
        return ResultUtils.success(result);
    }

    /**
     * 获取签到状态
     *
     * @param request HTTP请求
     * @return 签到状态信息
     */
    @GetMapping("/status")
    public BaseResponse<Map<String, Object>> getSignInStatus(HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        Map<String, Object> status = signInRecordService.getSignInStatus(loginUser.getId());
        return ResultUtils.success(status);
    }
}
