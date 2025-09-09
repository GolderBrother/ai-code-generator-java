package com.yupi.yuaicodemother.model.dto.user;

import lombok.Data;

import java.io.Serializable;

/**
 * 绑定用户邮箱请求
 */
@Data
public class BindUserEmailRequest implements Serializable {

    /**
     * 邮箱地址
     */
    private String email;

    /**
     * 验证码
     */
    private String code;

    private static final long serialVersionUID = 1L;
}
