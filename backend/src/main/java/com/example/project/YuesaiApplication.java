package com.example.project;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 跃赛——基于 Spring Boot 的体育赛事报名管理系统启动类。
 */
@SpringBootApplication
@MapperScan("com.example.project.mapper")
public class YuesaiApplication {

    public static void main(String[] args) {
        SpringApplication.run(YuesaiApplication.class, args);
    }
}
