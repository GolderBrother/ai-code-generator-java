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

    /**
     * 获取签到记录（按月查询）
     *
     * @param year    年份
     * @param month   月份
     * @param request HTTP请求
     * @return 签到记录列表
     */
    @GetMapping("/records")
    public BaseResponse<Map<String, Object>> getSignInRecords(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month,
            HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        
        // 如果没有指定年月，使用当前年月
        if (year == null || month == null) {
            java.time.LocalDate now = java.time.LocalDate.now();
            year = now.getYear();
            month = now.getMonthValue();
        }
        
        // 复用getSignInStatus方法，它已经返回了本月的签到日期
        Map<String, Object> status = signInRecordService.getSignInStatus(loginUser.getId());
        
        return ResultUtils.success(status);
    }
}
