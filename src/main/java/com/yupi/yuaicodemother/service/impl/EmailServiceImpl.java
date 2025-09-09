package com.yupi.yuaicodemother.service.impl;

import com.yupi.yuaicodemother.service.EmailService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import jakarta.annotation.Resource;

/**
 * 邮件服务实现类
 */
@Service
@Slf4j
public class EmailServiceImpl implements EmailService {

    @Resource
    private JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Override
    public boolean sendVerificationCode(String email, String code) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(email);
            message.setSubject("CodeGen AI 智能应用生成平台 - 邮箱验证");
            
            // 构建邮件内容
            String content = buildEmailContent(code);
            message.setText(content);
            
            mailSender.send(message);
            log.info("验证码邮件发送成功，邮箱：{}", email);
            return true;
        } catch (Exception e) {
            log.error("验证码邮件发送失败，邮箱：{}，错误：{}", email, e.getMessage());
            return false;
        }
    }

    /**
     * 构建邮件内容
     */
    private String buildEmailContent(String code) {
        return "CodeGen AI 智能应用生成平台\n\n" +
                "尊敬的用户：\n" +
                "您好！感谢您使用CodeGen AI 智能应用生成平台，您的账号正在进行邮箱验证，验证码为：" + code + " ，有效期5分钟，请尽快填写验证码完成验证！\n\n" +
                "Dear user:\n" +
                "Hello! Thanks for using CodeLoom AI Intelligent Application Generation Platform, your account is being authenticated by email, the verification code is: " + code + " , valid for 5 minutes. Please fill in the verification code as soon as possible!\n\n" +
                "CodeGen\n\n" +
                "此电子邮件仅限本人查看，请勿泄露和转发。如非本人操作，请忽略此邮件，感谢您的支持！\n\n" +
                "This email is for personal viewing only. Please do not disclose or forward it. If not operated by myself, please ignore this email. Thank you for your support!\n\n" +
                "此邮件为系统邮件，请勿回复！\n" +
                "Please do not reply to this system email!";
    }
}
