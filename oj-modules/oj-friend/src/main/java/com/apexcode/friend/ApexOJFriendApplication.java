package com.apexcode.friend;

import com.apexcode.common.mybatis.message.InboxNotificationService;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Import;

@MapperScan({"com.apexcode.friend.**.mapper", "com.apexcode.common.mybatis.message.mapper"})
@Import(InboxNotificationService.class)
@SpringBootApplication
@EnableFeignClients(basePackages = "com.apexcode.api")
public class ApexOJFriendApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApexOJFriendApplication.class,args);
    }
}
