package com.apexcode.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;

@SpringBootApplication(exclude = DataSourceAutoConfiguration.class)
public class ApexOJGatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(ApexOJGatewayApplication.class,args);
    }
}
