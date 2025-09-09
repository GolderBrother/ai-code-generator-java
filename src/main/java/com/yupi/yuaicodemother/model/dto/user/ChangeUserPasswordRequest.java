package com.yupi.yuaicodemother.model.dto.user;

import lombok.Data;

import java.io.Serializable;

/**
 * 修改用户密码请求
 */
@Data
public class ChangeUserPasswordRequest implements Serializable {

    /**
     * 新密码
     */
    private String newPassword;

    private static final long serialVersionUID = 1L;
}
