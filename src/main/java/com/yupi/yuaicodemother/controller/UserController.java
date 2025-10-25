package com.yupi.yuaicodemother.controller;

import cn.hutool.core.bean.BeanUtil;
import com.mybatisflex.core.paginate.Page;
import com.yupi.yuaicodemother.annotation.AuthCheck;
import com.yupi.yuaicodemother.common.BaseResponse;
import com.yupi.yuaicodemother.common.DeleteRequest;
import com.yupi.yuaicodemother.common.ResultUtils;
import com.yupi.yuaicodemother.constant.UserConstant;
import com.yupi.yuaicodemother.exception.BusinessException;
import com.yupi.yuaicodemother.exception.ErrorCode;
import com.yupi.yuaicodemother.exception.ThrowUtils;
import com.yupi.yuaicodemother.model.dto.user.*;
import com.yupi.yuaicodemother.model.vo.LoginUserVO;
import com.yupi.yuaicodemother.model.vo.UserVO;
import com.yupi.yuaicodemother.service.PointsService;
import com.yupi.yuaicodemother.service.EmailService;
import com.yupi.yuaicodemother.service.VerificationCodeService;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import com.yupi.yuaicodemother.model.entity.User;
import com.yupi.yuaicodemother.service.UserService;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 用户 控制层。
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@RestController
@RequestMapping("/user")
public class UserController {

    @Resource
    private UserService userService;

    @Resource
    private PointsService pointsService;

    @Resource
    private EmailService emailService;

    @Resource
    private VerificationCodeService verificationCodeService;

    /**
     * 用户注册
     *
     * @param userRegisterRequest 用户注册请求
     * @return 注册结果
     */
    @PostMapping("/register")
    public BaseResponse<Long> userRegister(@RequestBody UserRegisterRequest userRegisterRequest) {
        ThrowUtils.throwIf(userRegisterRequest == null, ErrorCode.PARAMS_ERROR);
        
        String email = userRegisterRequest.getEmail();
        String emailCode = userRegisterRequest.getEmailCode();
        
        // 如果提供了邮箱和验证码，使用邮箱注册
        if (email != null && !email.trim().isEmpty() && emailCode != null && !emailCode.trim().isEmpty()) {
            String userPassword = userRegisterRequest.getUserPassword();
            String checkPassword = userRegisterRequest.getCheckPassword();
            long result = userService.emailRegister(email, emailCode, userPassword, checkPassword);
            return ResultUtils.success(result);
        }
        
        // 否则使用账号密码注册
        String userAccount = userRegisterRequest.getUserAccount();
        String userPassword = userRegisterRequest.getUserPassword();
        String checkPassword = userRegisterRequest.getCheckPassword();
        long result = userService.userRegister(userAccount, userPassword, checkPassword);
        return ResultUtils.success(result);
    }

    /**
     * 用户登录
     *
     * @param userLoginRequest 用户登录请求
     * @param request          请求对象
     * @return 脱敏后的用户登录信息
     */
    @PostMapping("/login")
    public BaseResponse<LoginUserVO> userLogin(@RequestBody UserLoginRequest userLoginRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(userLoginRequest == null, ErrorCode.PARAMS_ERROR);
        String userAccount = userLoginRequest.getUserAccount();
        String userPassword = userLoginRequest.getUserPassword();
        LoginUserVO loginUserVO = userService.userLogin(userAccount, userPassword, request);
        return ResultUtils.success(loginUserVO);
    }

    @GetMapping("/get/login")
    public BaseResponse<LoginUserVO> getLoginUser(HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        return ResultUtils.success(userService.getLoginUserVO(loginUser));
    }

    /**
     * 用户注销
     *
     * @param request 请求对象
     * @return
     */
    @PostMapping("/logout")
    public BaseResponse<Boolean> userLogout(HttpServletRequest request) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR);
        boolean result = userService.userLogout(request);
        return ResultUtils.success(result);
    }

    /**
     * 创建用户
     */
    @PostMapping("/add")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Long> addUser(@RequestBody UserAddRequest userAddRequest) {
        ThrowUtils.throwIf(userAddRequest == null, ErrorCode.PARAMS_ERROR);
        String userPassword = userAddRequest.getUserPassword();
        ThrowUtils.throwIf(userPassword == null || userPassword.trim().isEmpty(), ErrorCode.PARAMS_ERROR, "密码不能为空");
        ThrowUtils.throwIf(userPassword.length() < 6, ErrorCode.PARAMS_ERROR, "密码长度不能少于6位");
        
        User user = new User();
        BeanUtil.copyProperties(userAddRequest, user);
        // // 默认密码 12345678
        // final String DEFAULT_PASSWORD = "12345678";
        // String encryptPassword = userService.getEncryptPassword(DEFAULT_PASSWORD);
        String encryptPassword = userService.getEncryptPassword(userPassword);
        user.setUserPassword(encryptPassword);


        boolean result = userService.save(user);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(user.getId());
    }

    /**
     * 根据 id 获取用户（仅管理员）
     */
    @GetMapping("/get")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<User> getUserById(long id) {
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);
        User user = userService.getById(id);
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_FOUND_ERROR);
        return ResultUtils.success(user);
    }

    /**
     * 根据 id 获取包装类
     */
    @GetMapping("/get/vo")
    public BaseResponse<UserVO> getUserVOById(long id) {
        BaseResponse<User> response = getUserById(id);
        User user = response.getData();
        return ResultUtils.success(userService.getUserVO(user));
    }

    /**
     * 删除用户
     */
    @PostMapping("/delete")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> deleteUser(@RequestBody DeleteRequest deleteRequest) {
        if (deleteRequest == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        boolean b = userService.removeById(deleteRequest.getId());
        return ResultUtils.success(b);
    }

    /**
     * 更新用户
     */
    @PostMapping("/update")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> updateUser(@RequestBody UserUpdateRequest userUpdateRequest) {
        if (userUpdateRequest == null || userUpdateRequest.getId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User user = new User();
        BeanUtil.copyProperties(userUpdateRequest, user);
        boolean result = userService.updateById(user);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(true);
    }

    /**
     * 分页获取用户封装列表（仅管理员）
     *
     * @param userQueryRequest 查询请求参数
     */
    @PostMapping("/list/page/vo")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Page<UserVO>> listUserVOByPage(@RequestBody UserQueryRequest userQueryRequest) {
        ThrowUtils.throwIf(userQueryRequest == null, ErrorCode.PARAMS_ERROR);
        long pageNum = userQueryRequest.getPageNum();
        long pageSize = userQueryRequest.getPageSize();
        Page<User> userPage = userService.page(Page.of(pageNum, pageSize),
                userService.getQueryWrapper(userQueryRequest));
        // 数据脱敏
        Page<UserVO> userVOPage = new Page<>(pageNum, pageSize, userPage.getTotalRow());
        List<UserVO> userVOList = userService.getUserVOList(userPage.getRecords());
        userVOPage.setRecords(userVOList);
        return ResultUtils.success(userVOPage);
    }

    /**
     * 更新用户自己的信息
     */
    @PostMapping("/update/my")
    public BaseResponse<Boolean> updateMyUser(@RequestBody UserUpdateMyRequest userUpdateMyRequest,
                                              HttpServletRequest request) {
        ThrowUtils.throwIf(userUpdateMyRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        boolean result = userService.updateMyUser(userUpdateMyRequest, loginUser);
        return ResultUtils.success(result);
    }

    /**
     * 获取用户积分
     */
    @GetMapping("/points")
    public BaseResponse<Integer> getUserPoints(HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        Integer points = userService.getUserPoints(loginUser.getId());
        return ResultUtils.success(points);
    }

    /**
     * 发送邮箱验证码
     */
    @PostMapping("/send-email-code")
    public BaseResponse<Boolean> sendEmailCode(@RequestBody SendEmailCodeRequest sendEmailCodeRequest) {
        ThrowUtils.throwIf(sendEmailCodeRequest == null, ErrorCode.PARAMS_ERROR);
        String email = sendEmailCodeRequest.getEmail();
        ThrowUtils.throwIf(email == null || email.trim().isEmpty(), ErrorCode.PARAMS_ERROR, "邮箱不能为空");
        
        // 生成验证码
        String code = verificationCodeService.generateCode();
        
        // 发送邮件
        boolean sendResult = emailService.sendVerificationCode(email, code);
        if (!sendResult) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "邮件发送失败");
        }
        
        // 存储验证码到Redis，有效期5分钟
        verificationCodeService.storeCode(email, code, 5);
        
        return ResultUtils.success(true);
    }

    /**
     * 绑定用户邮箱
     */
    @PostMapping("/bind-email")
    public BaseResponse<Boolean> bindUserEmail(@RequestBody BindUserEmailRequest bindUserEmailRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(bindUserEmailRequest == null, ErrorCode.PARAMS_ERROR);
        String email = bindUserEmailRequest.getEmail();
        String code = bindUserEmailRequest.getCode();
        ThrowUtils.throwIf(email == null || email.trim().isEmpty(), ErrorCode.PARAMS_ERROR, "邮箱不能为空");
        ThrowUtils.throwIf(code == null || code.trim().isEmpty(), ErrorCode.PARAMS_ERROR, "验证码不能为空");
        
        // 验证验证码
        boolean isValid = verificationCodeService.verifyCode(email, code);
        if (!isValid) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "验证码错误或已过期");
        }
        
        // 获取当前登录用户
        User loginUser = userService.getLoginUser(request);
        
        // 更新用户邮箱
        boolean result = userService.bindUserEmail(loginUser.getId(), email);
        return ResultUtils.success(result);
    }

    /**
     * 修改用户密码
     */
    @PostMapping("/change-password")
    public BaseResponse<Boolean> changeUserPassword(@RequestBody ChangeUserPasswordRequest changeUserPasswordRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(changeUserPasswordRequest == null, ErrorCode.PARAMS_ERROR);
        String newPassword = changeUserPasswordRequest.getNewPassword();
        ThrowUtils.throwIf(newPassword == null || newPassword.trim().isEmpty(), ErrorCode.PARAMS_ERROR, "新密码不能为空");
        ThrowUtils.throwIf(newPassword.length() < 6, ErrorCode.PARAMS_ERROR, "密码长度不能少于6位");
        
        // 获取当前登录用户
        User loginUser = userService.getLoginUser(request);
        
        // 修改密码
        boolean result = userService.changeUserPassword(loginUser.getId(), newPassword);
        return ResultUtils.success(result);
    }

    /**
     * 重置密码（通过邮箱验证码）
     */
    @PostMapping("/reset-password")
    public BaseResponse<Boolean> resetPassword(@RequestBody UserResetPasswordRequest resetPasswordRequest) {
        ThrowUtils.throwIf(resetPasswordRequest == null, ErrorCode.PARAMS_ERROR);
        String userEmail = resetPasswordRequest.getUserEmail();
        String emailCode = resetPasswordRequest.getEmailCode();
        String newPassword = resetPasswordRequest.getNewPassword();
        String checkPassword = resetPasswordRequest.getCheckPassword();

        boolean result = userService.resetPassword(userEmail, emailCode, newPassword, checkPassword);
        return ResultUtils.success(result);
    }
}
