package com.apexcode.judge;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.apexcode.**.mapper")
public class ApexOJJudgeApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApexOJJudgeApplication.class,args);
    }
}
