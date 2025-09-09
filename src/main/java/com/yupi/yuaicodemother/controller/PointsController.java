package com.yupi.yuaicodemother.controller;

import com.mybatisflex.core.paginate.Page;
import com.yupi.yuaicodemother.annotation.AuthCheck;
import com.yupi.yuaicodemother.common.BaseResponse;
import com.yupi.yuaicodemother.common.ResultUtils;
import com.yupi.yuaicodemother.constant.UserConstant;
import com.yupi.yuaicodemother.exception.BusinessException;
import com.yupi.yuaicodemother.exception.ErrorCode;
import com.yupi.yuaicodemother.model.dto.points.PointsRecordQueryRequest;
import com.yupi.yuaicodemother.model.entity.User;
import com.yupi.yuaicodemother.model.vo.PointsRecordVO;
import com.yupi.yuaicodemother.service.PointsService;
import com.yupi.yuaicodemother.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

/**
 * 积分控制器
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@RestController
@RequestMapping("/points")
public class PointsController {

    @Resource
    private PointsService pointsService;

    @Resource
    private UserService userService;

    /**
     * 用户签到
     */
    @PostMapping("/checkin")
    public BaseResponse<Integer> checkIn(HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        Integer points = pointsService.userCheckIn(loginUser.getId());
        if (points > 0) {
            // 更新用户积分
            loginUser.setPoints(loginUser.getPoints() + points);
            userService.updateById(loginUser);
        }
        return ResultUtils.success(points);
    }

    /**
     * 检查今日是否已签到
     */
    @GetMapping("/checkin/status")
    public BaseResponse<Boolean> getCheckInStatus(HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        boolean hasCheckedIn = pointsService.hasCheckedInToday(loginUser.getId());
        return ResultUtils.success(hasCheckedIn);
    }

    /**
     * 获取积分记录分页列表
     */
    @PostMapping("/record/page")
    public BaseResponse<Page<PointsRecordVO>> getPointsRecordPage(@RequestBody PointsRecordQueryRequest pointsRecordQueryRequest,
                                                                  HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        Page<PointsRecordVO> pointsRecordVOPage = pointsService.getPointsRecordPage(pointsRecordQueryRequest, loginUser.getId());
        return ResultUtils.success(pointsRecordVOPage);
    }

    /**
     * 获取用户总积分
     */
    @GetMapping("/total")
    public BaseResponse<Integer> getUserTotalPoints(HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        Integer totalPoints = pointsService.getUserTotalPoints(loginUser.getId());
        return ResultUtils.success(totalPoints);
    }

    /**
     * 获取积分规则说明
     */
    @GetMapping("/rules")
    public BaseResponse<Object> getPointsRules() {
        // 返回积分规则说明
        return ResultUtils.success("积分规则说明");
    }
}
