package com.apexcode.friend;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.web.servlet.ServletComponentScan;
import org.springframework.cloud.openfeign.EnableFeignClients;


@MapperScan("com.apexcode.friend.**.mapper")
@SpringBootApplication
@EnableFeignClients(basePackages = "com.apexcode.api")
public class ApexOJFriendApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApexOJFriendApplication.class,args);
    }
}
