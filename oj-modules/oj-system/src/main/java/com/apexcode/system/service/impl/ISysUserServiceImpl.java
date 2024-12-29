package com.apexcode.system.service.impl;

import com.apexcode.common.core.domain.Result;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.system.domain.SysUser;
import com.apexcode.system.domain.sysuser.dto.LoginDTO;
import com.apexcode.system.service.ISysUserService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.stereotype.Service;

@Service
public class ISysUserServiceImpl implements ISysUserService {
    @Override
    public Result<Void> login(LoginDTO loginDTO) {
        // 通过账号去数据库中查询对应的用户信息
        LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
        // select password from tb_sys_user where user_account = #{userAccount}
        SysUser sysUser = sysUserMapper.selectOne(
                queryWrapper.select(SysUser::getPassword)
                        .eq(SysUser::getUserAccount, userAccount)
        );

        Result<Void> loginResult = new Result<>();
        if (sysUser == null) {
            loginResult.setCode(ResultCode.FAILED_USER_EXISTS.getCode());
            loginResult.setMsg(ResultCode.FAILED_USER_EXISTS.getMsg());
            return loginResult;
        }

        if (sysUser.getPassword().equals(password)) {
            loginResult.setCode(ResultCode.SUCCESS.getCode());
            loginResult.setMsg(ResultCode.SUCCESS.getMsg());
            return loginResult;
        }

        loginResult.setCode(ResultCode.FAILED_LOGIN.getCode());
        loginResult.setMsg(ResultCode.FAILED_LOGIN.getMsg());
        return loginResult;
    }
}
