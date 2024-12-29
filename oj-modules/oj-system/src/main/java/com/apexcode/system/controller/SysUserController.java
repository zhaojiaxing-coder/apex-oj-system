package com.apexcode.system.controller;

import com.apexcode.common.core.domain.Result;
import com.apexcode.system.domain.sysuser.dto.LoginDTO;
import com.apexcode.system.service.ISysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController("/sysuser")
public class SysUserController {

    @Autowired
    private ISysUserService sysUserService;

    @PostMapping("/login")
    public Result<Void>  login(@RequestBody LoginDTO loginDTO){
        return sysUserService.login(loginDTO);
    }
}
