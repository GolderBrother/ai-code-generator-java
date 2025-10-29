package com.yupi.yuaicodemother.controller;

import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;
import com.yupi.yuaicodemother.annotation.AuthCheck;
import com.yupi.yuaicodemother.common.BaseResponse;
import com.yupi.yuaicodemother.common.ResultUtils;
import com.yupi.yuaicodemother.constant.UserConstant;
import com.yupi.yuaicodemother.exception.BusinessException;
import com.yupi.yuaicodemother.exception.ErrorCode;
import com.yupi.yuaicodemother.mapper.PointsRecordMapper;
import com.yupi.yuaicodemother.model.dto.points.PointsRecordQueryRequest;
import com.yupi.yuaicodemother.model.entity.PointsRecord;
import com.yupi.yuaicodemother.model.entity.User;
import com.yupi.yuaicodemother.model.vo.PointsRecordVO;
import com.yupi.yuaicodemother.service.PointsService;
import com.yupi.yuaicodemother.service.UserService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

    @Resource
    private PointsRecordMapper pointsRecordMapper;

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

    /**
     * 获取积分概览（新增）
     */
    @GetMapping("/overview")
    public BaseResponse<Map<String, Object>> getPointsOverview(HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        
        // 获取用户积分信息
        Integer availablePoints = loginUser.getPoints() != null ? loginUser.getPoints() : 0;
        
        Map<String, Object> result = new HashMap<>();
        result.put("availablePoints", availablePoints);
        result.put("totalEarned", 0);  // 可以后续从积分记录计算
        result.put("totalConsumed", 0);  // 可以后续从积分记录计算
        
        return ResultUtils.success(result);
    }

    /**
     * 获取积分记录列表（新增）
     */
    @GetMapping("/records")
    public BaseResponse<List<PointsRecord>> getPointsRecords(
            @RequestParam(required = false) String type,
            HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        
        // 构建查询条件
        QueryWrapper queryWrapper = QueryWrapper.create()
                .from(PointsRecord.class)
                .where("user_id = {0}", loginUser.getId())
                .orderBy("create_time desc");
        
        if (type != null && !type.isEmpty() && !"ALL".equals(type)) {
            queryWrapper.and("type = {0}", type);
        }
        
        List<PointsRecord> records = pointsRecordMapper.selectListByQuery(queryWrapper);
        return ResultUtils.success(records);
    }

    /**
     * 获取当前用户积分（新增）
     */
    @GetMapping("/current")
    public BaseResponse<Map<String, Integer>> getCurrentPoints(HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        
        Map<String, Integer> result = new HashMap<>();
        result.put("availablePoints", loginUser.getPoints() != null ? loginUser.getPoints() : 0);
        result.put("frozenPoints", 0);
        
        return ResultUtils.success(result);
    }
}
