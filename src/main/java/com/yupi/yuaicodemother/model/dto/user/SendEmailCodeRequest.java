package com.yupi.yuaicodemother.model.dto.user;

import lombok.Data;

import java.io.Serializable;

/**
 * 发送邮箱验证码请求
 */
@Data
public class SendEmailCodeRequest implements Serializable {

    /**
     * 邮箱地址
     */
    private String email;

    private static final long serialVersionUID = 1L;
}
