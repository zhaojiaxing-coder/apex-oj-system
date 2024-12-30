package com.apexcode.system.controller;

import com.apexcode.common.core.domain.Result;
import com.apexcode.system.domain.sysuser.dto.LoginDTO;
import com.apexcode.system.service.ISysUserService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/sysUser")
@Tag(name = " 管理员用户API")
public class SysUserController {

    @Autowired
    private ISysUserService sysUserService;

    @PostMapping("/login")
    public Result<Void>  login(@RequestBody LoginDTO loginDTO){
        return sysUserService.login(loginDTO);
    }
}
