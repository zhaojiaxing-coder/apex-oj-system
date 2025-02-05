package com.apexcode.friend;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;


@MapperScan("com.apexcode.friend.**.mapper")
@SpringBootApplication
public class ApexOJFriendApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApexOJFriendApplication.class,args);
    }
}
