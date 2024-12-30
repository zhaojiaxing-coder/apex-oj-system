package com.apexcode.system.service.impl;

import com.apexcode.common.core.domain.R;

import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.system.domain.SysUser;
import com.apexcode.system.domain.sysuser.dto.LoginDTO;
import com.apexcode.system.mapper.SysUserMapper;
import com.apexcode.system.service.ISysUserService;
import com.apexcode.system.utils.BCryptUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ISysUserServiceImpl implements ISysUserService {

    @Autowired
    private SysUserMapper sysUserMapper;

    @Override
    public R<Void> login(LoginDTO loginDTO) {
        int a = 100/0;
        // 通过账号去数据库中查询对应的用户信息
        LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
        // select password from tb_sys_user where user_account = #{userAccount}
        SysUser sysUser = sysUserMapper.selectOne(
                queryWrapper.select(SysUser::getPassword)
                        .eq(SysUser::getUserAccount, loginDTO.getUserAccount())
        );

        R<Void> loginResult = new R<>();
        if (sysUser == null) {
            return R.fail(ResultCode.FAILED_USER_NOT_EXISTS);
        }

        if (BCryptUtils.matchesPassword(loginDTO.getPassword(),sysUser.getPassword())) {
            return R.ok();
        }

        return R.fail(ResultCode.FAILED_LOGIN);
    }
}
