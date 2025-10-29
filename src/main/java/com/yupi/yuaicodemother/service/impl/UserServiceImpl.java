package com.yupi.yuaicodemother.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.mybatisflex.core.query.QueryWrapper;
import com.mybatisflex.spring.service.impl.ServiceImpl;
import com.yupi.yuaicodemother.exception.BusinessException;
import com.yupi.yuaicodemother.exception.ErrorCode;
import com.yupi.yuaicodemother.model.dto.user.UserQueryRequest;
import com.yupi.yuaicodemother.model.dto.user.UserUpdateMyRequest;
import com.yupi.yuaicodemother.model.entity.User;
import com.yupi.yuaicodemother.mapper.UserMapper;
import com.yupi.yuaicodemother.model.enums.UserRoleEnum;
import com.yupi.yuaicodemother.model.vo.LoginUserVO;
import com.yupi.yuaicodemother.model.vo.UserVO;
import com.yupi.yuaicodemother.service.UserService;
import com.yupi.yuaicodemother.service.PointsService;
import com.yupi.yuaicodemother.service.VerificationCodeService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import jakarta.annotation.Resource;

import static com.yupi.yuaicodemother.constant.UserConstant.USER_LOGIN_STATE;

/**
 * 用户 服务层实现。
 *
 * @author <a href="https://github.com/GolderBrother">James</a>
 */
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements UserService {

    @Resource
    private PointsService pointsService;

    @Resource
    private VerificationCodeService verificationCodeService;

    @Override
    public long userRegister(String userAccount, String userPassword, String checkPassword) {
        // 1. 校验参数
        if (StrUtil.hasBlank(userAccount, userPassword, checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }
        if (userAccount.length() < 4) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号长度过短");
        }
        if (userPassword.length() < 8 || checkPassword.length() < 8) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "密码长度过短");
        }
        if (!userPassword.equals(checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "两次输入的密码不一致");
        }
        // 2. 查询用户是否已存在
        QueryWrapper queryWrapper = new QueryWrapper();
        queryWrapper.eq("userAccount", userAccount);
        long count = this.mapper.selectCountByQuery(queryWrapper);
        if (count > 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号重复");
        }
        // 3. 加密密码
        String encryptPassword = getEncryptPassword(userPassword);
        // 4. 创建用户，插入数据库
        User user = new User();
        user.setUserAccount(userAccount);
        user.setUserPassword(encryptPassword);
        user.setUserName("无名");
        user.setUserRole(UserRoleEnum.USER.getValue());
        user.setPoints(30); // 注册送30积分
        user.setInviteCode(generateInviteCode()); // 生成邀请码
        boolean saveResult = this.save(user);
        if (!saveResult) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "注册失败，数据库错误");
        }
        
        // 5. 添加注册积分记录
        pointsService.addPointsRecord(user.getId(), "用户注册", 30, "REGISTER", null);
        
        return user.getId();
    }

    @Override
    public LoginUserVO getLoginUserVO(User user) {
        if (user == null) {
            return null;
        }
        LoginUserVO loginUserVO = new LoginUserVO();
        BeanUtil.copyProperties(user, loginUserVO);
        return loginUserVO;
    }

    @Override
    public LoginUserVO userLogin(String userAccount, String userPassword, HttpServletRequest request) {
        // 1. 校验参数
        if (StrUtil.hasBlank(userAccount, userPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }
        if (userAccount.length() < 4) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号长度过短");
        }
        if (userPassword.length() < 8) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "密码长度过短");
        }
        // 2. 加密
        String encryptPassword = getEncryptPassword(userPassword);
        // 3. 查询用户是否存在
        QueryWrapper queryWrapper = new QueryWrapper();
        queryWrapper.eq("userAccount", userAccount);
        queryWrapper.eq("userPassword", encryptPassword);
        User user = this.mapper.selectOneByQuery(queryWrapper);
        if (user == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户不存在或密码错误");
        }
        // 4. 如果用户存在，记录用户的登录态
        request.getSession().setAttribute(USER_LOGIN_STATE, user);
        // 5. 返回脱敏的用户信息
        return this.getLoginUserVO(user);
    }

    @Override
    public User getLoginUser(HttpServletRequest request) {
        // 先判断用户是否登录
        Object userObj = request.getSession().getAttribute(USER_LOGIN_STATE);
        User currentUser = (User) userObj;
        if (currentUser == null || currentUser.getId() == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        // 从数据库查询当前用户信息
        long userId = currentUser.getId();
        currentUser = this.getById(userId);
        if (currentUser == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        return currentUser;
    }

    @Override
    public UserVO getUserVO(User user) {
        if (user == null) {
            return null;
        }
        UserVO userVO = new UserVO();
        BeanUtil.copyProperties(user, userVO);
        return userVO;
    }

    @Override
    public List<UserVO> getUserVOList(List<User> userList) {
        if (CollUtil.isEmpty(userList)) {
            return new ArrayList<>();
        }
        return userList.stream()
                .map(this::getUserVO)
                .collect(Collectors.toList());
    }

    @Override
    public boolean userLogout(HttpServletRequest request) {
        // 先判断用户是否登录
        Object userObj = request.getSession().getAttribute(USER_LOGIN_STATE);
        if (userObj == null) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "用户未登录");
        }
        // 移除登录态
        request.getSession().removeAttribute(USER_LOGIN_STATE);
        return true;
    }

    @Override
    public QueryWrapper getQueryWrapper(UserQueryRequest userQueryRequest) {
        if (userQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数为空");
        }
        Long id = userQueryRequest.getId();
        String userAccount = userQueryRequest.getUserAccount();
        String userName = userQueryRequest.getUserName();
        String userProfile = userQueryRequest.getUserProfile();
        String userRole = userQueryRequest.getUserRole();
        String sortField = userQueryRequest.getSortField();
        String sortOrder = userQueryRequest.getSortOrder();
        QueryWrapper queryWrapper = QueryWrapper.create()
                .eq("id", id) // where id = ${id}
                .like("userAccount", userAccount)
                .like("userName", userName)
                .like("userProfile", userProfile);
        
        // 只有当userRole不为空时才添加角色条件
        if (userRole != null && !userRole.trim().isEmpty()) {
            queryWrapper.eq("userRole", userRole);
        }
        
        return queryWrapper.orderBy(sortField, "ascend".equals(sortOrder));
    }

    @Override
    public String getEncryptPassword(String userPassword) {
        // 盐值，混淆密码
        final String SALT = "yupi";
        return DigestUtils.md5DigestAsHex((userPassword + SALT).getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public boolean updateMyUser(UserUpdateMyRequest userUpdateMyRequest, User loginUser) {
        if (userUpdateMyRequest == null || loginUser == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        
        // 更新用户信息
        if (StrUtil.isNotBlank(userUpdateMyRequest.getUserName())) {
            loginUser.setUserName(userUpdateMyRequest.getUserName());
        }
        if (StrUtil.isNotBlank(userUpdateMyRequest.getUserAvatar())) {
            loginUser.setUserAvatar(userUpdateMyRequest.getUserAvatar());
        }
        if (StrUtil.isNotBlank(userUpdateMyRequest.getUserProfile())) {
            loginUser.setUserProfile(userUpdateMyRequest.getUserProfile());
        }
        if (StrUtil.isNotBlank(userUpdateMyRequest.getEmail())) {
            loginUser.setEmail(userUpdateMyRequest.getEmail());
        }
        
        return this.updateById(loginUser);
    }

    @Override
    public Integer getUserPoints(Long userId) {
        if (userId == null) {
            return 0;
        }
        User user = this.getById(userId);
        return user != null ? user.getPoints() : 0;
    }

    @Override
    public boolean bindUserEmail(Long userId, String email) {
        if (userId == null || email == null || email.trim().isEmpty()) {
            return false;
        }
        
        User user = this.getById(userId);
        if (user == null) {
            return false;
        }
        
        user.setEmail(email);
        return this.updateById(user);
    }

    @Override
    public boolean changeUserPassword(Long userId, String newPassword) {
        if (userId == null || newPassword == null || newPassword.trim().isEmpty()) {
            return false;
        }
        
        User user = this.getById(userId);
        if (user == null) {
            return false;
        }
        
        // 加密新密码
        String encryptPassword = getEncryptPassword(newPassword);
        user.setUserPassword(encryptPassword);
        
        return this.updateById(user);
    }

    @Override
    public long emailRegister(String email, String emailCode, String userPassword, String checkPassword) {
        // 1. 校验参数
        if (StrUtil.hasBlank(email, emailCode, userPassword, checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }
        
        // 2. 验证邮箱格式
        if (!email.matches("^[a-zA-Z0-9_-]+@[a-zA-Z0-9_-]+(\\.[a-zA-Z0-9_-]+)+$")) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "邮箱格式不正确");
        }
        
        // 3. 验证密码
        if (userPassword.length() < 8 || checkPassword.length() < 8) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "密码长度过短");
        }
        if (!userPassword.equals(checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "两次输入的密码不一致");
        }
        
        // 4. 先查询邮箱是否已被注册(避免验证码被提前消费)
        QueryWrapper queryWrapper = new QueryWrapper();
        queryWrapper.eq("email", email);
        long count = this.mapper.selectCountByQuery(queryWrapper);
        if (count > 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "该邮箱已被注册");
        }
        
        // 5. 验证邮箱验证码(放在最后验证,避免验证码被提前删除)
        boolean isValid = verificationCodeService.verifyCode(email, emailCode);
        if (!isValid) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "验证码错误或已过期");
        }
        
        // 6. 加密密码
        String encryptPassword = getEncryptPassword(userPassword);
        
        // 7. 创建用户，插入数据库
        User user = new User();
        // 使用邮箱前缀作为账号
        String userAccount = email.substring(0, email.indexOf("@"));
        // 如果账号已存在，添加随机后缀
        QueryWrapper accountQueryWrapper = new QueryWrapper();
        accountQueryWrapper.eq("userAccount", userAccount);
        if (this.mapper.selectCountByQuery(accountQueryWrapper) > 0) {
            userAccount = userAccount + "_" + System.currentTimeMillis() % 10000;
        }
        
        user.setUserAccount(userAccount);
        user.setEmail(email);
        user.setUserPassword(encryptPassword);
        user.setUserName(userAccount);
        user.setUserRole(UserRoleEnum.USER.getValue());
        user.setPoints(30); // 注册送30积分
        user.setInviteCode(generateInviteCode()); // 生成邀请码
        
        boolean saveResult = this.save(user);
        if (!saveResult) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "注册失败，数据库错误");
        }
        
        // 8. 添加注册积分记录
        pointsService.addPointsRecord(user.getId(), "用户注册", 30, "REGISTER", null);
        
        // 9. 删除已使用的验证码
        verificationCodeService.deleteCode(email);
        
        return user.getId();
    }

    @Override
    public boolean resetPassword(String userEmail, String emailCode, String newPassword, String checkPassword) {
        // 1. 校验参数
        if (StrUtil.hasBlank(userEmail, emailCode, newPassword, checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数错误");
        }

        // 2. 校验邮箱格式
        if (!userEmail.matches("^[a-zA-Z0-9_-]+@[a-zA-Z0-9_-]+(\\.[a-zA-Z0-9_-]+)+$")) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "邮箱格式不正确");
        }

        // 3. 验证邮箱验证码
        boolean codeValid = verificationCodeService.verifyCode(userEmail, emailCode);
        if (!codeValid) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "验证码错误或已过期");
        }

        // 4. 验证两次密码是否一致
        if (!newPassword.equals(checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "两次输入的密码不一致");
        }

        // 5. 验证密码长度
        if (newPassword.length() < 8 || newPassword.length() > 20) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "密码长度必须在8-20位之间");
        }

        // 6. 查询用户是否存在
        QueryWrapper queryWrapper = QueryWrapper.create();
        queryWrapper.eq("email", userEmail);
        User user = this.mapper.selectOneByQuery(queryWrapper);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "该邮箱未注册");
        }

        // 7. 加密新密码
        String encryptPassword = getEncryptPassword(newPassword);

        // 8. 更新用户密码
        user.setUserPassword(encryptPassword);
        boolean result = this.updateById(user);
        if (!result) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "密码重置失败");
        }

        return true;
    }

    /**
     * 生成邀请码
     */
    private String generateInviteCode() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
    }
}
