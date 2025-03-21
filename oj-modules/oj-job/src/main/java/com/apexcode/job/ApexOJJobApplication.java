package com.apexcode.job;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.apexcode.job.**.mapper")
public class ApexOJJobApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApexOJJobApplication.class,args);
    }
}
