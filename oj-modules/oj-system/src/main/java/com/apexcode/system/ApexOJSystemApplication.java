package com.apexcode.system;

import com.apexcode.common.mybatis.message.InboxNotificationService;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;

@SpringBootApplication
@MapperScan({"com.apexcode.system.**.mapper", "com.apexcode.common.mybatis.message.mapper"})
@Import(InboxNotificationService.class)
public class ApexOJSystemApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApexOJSystemApplication.class,args);
    }
}
