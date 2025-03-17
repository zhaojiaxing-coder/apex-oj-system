package com.apexcode.system;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.apexcode.system.**.mapper")
public class ApexOJSystemApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApexOJSystemApplication.class,args);
    }
}

