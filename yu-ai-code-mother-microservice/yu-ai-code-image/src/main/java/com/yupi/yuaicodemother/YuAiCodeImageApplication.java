package com.yupi.yuaicodemother;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Image to Code Generation Application
 * 
 * @author yupi
 */
@SpringBootApplication
@EnableAsync
@EnableScheduling
public class YuAiCodeImageApplication {

    public static void main(String[] args) {
        SpringApplication.run(YuAiCodeImageApplication.class, args);
    }

}
