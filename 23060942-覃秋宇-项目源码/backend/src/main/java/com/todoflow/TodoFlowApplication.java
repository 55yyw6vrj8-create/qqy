package com.todoflow;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * TodoFlow 启动类
 */
@SpringBootApplication
@MapperScan("com.todoflow.mapper")
public class TodoFlowApplication {

    public static void main(String[] args) {
        SpringApplication.run(TodoFlowApplication.class, args);
    }
}
