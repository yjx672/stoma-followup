package com.hospital.stoma;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@MapperScan("com.hospital.stoma.modules.mapper")
public class StomaFollowupApplication {

    public static void main(String[] args) {
        SpringApplication.run(StomaFollowupApplication.class, args);
    }
}