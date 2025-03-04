package com.apexcode.system.test;

import com.apexcode.system.domain.sysuser.dto.ValidationDTO;
import com.apexcode.system.test.service.ITestService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;

@RestController
@RequestMapping("/test")
@Slf4j
public class TestController {

    @Autowired
    private ITestService testService;

    @GetMapping("/list")
    public List<?> list(){
        return testService.list();
    }

    @GetMapping("/log")
    public String log(){
        log.info("info");
        log.error("错误");
        return "日志测试";
    }

    @RequestMapping("/validation")
    public String validation(@Validated ValidationDTO validationDTO){
        return "参数注解成功!";
    }

    public static void main(String[] args) {
        LocalDate localDate = LocalDate.of(2020, 1, 1);
        System.out.println(localDate);
    }
}
