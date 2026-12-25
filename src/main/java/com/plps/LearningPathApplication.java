package com.plps;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@MapperScan("com.plps.**.mapper")
public class LearningPathApplication {

    public static void main(String[] args) {
        SpringApplication.run(LearningPathApplication.class, args);
    }
}
