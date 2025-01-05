package com.apexcode.system.service.impl;

import cn.hutool.core.lang.UUID;
import com.apexcode.common.core.constants.CacheConstants;
import com.apexcode.common.core.constants.JwtConstants;
import com.apexcode.common.core.domain.R;

import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.core.enums.UserIdentity;
import com.apexcode.common.redis.service.RedisService;
import com.apexcode.common.security.service.TokenService;
import com.apexcode.common.security.utils.JwtUtils;
import com.apexcode.system.domain.LoginUser;
import com.apexcode.system.domain.SysUser;
import com.apexcode.system.domain.sysuser.dto.LoginDTO;
import com.apexcode.system.mapper.SysUserMapper;
import com.apexcode.system.service.ISysUserService;
import com.apexcode.system.utils.BCryptUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;


@Service
@RefreshScope
public class ISysUserServiceImpl implements ISysUserService {
    @Value("${jwt.secret}")
    private String secret;

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private TokenService tokenService;

    @Override
    public R<String> login(LoginDTO loginDTO) {
        // 通过账号去数据库中查询对应的用户信息
        LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
        // select password from tb_sys_user where user_account = #{userAccount}
        SysUser sysUser = sysUserMapper.selectOne(
                queryWrapper.select(SysUser::getUserId,SysUser::getPassword)
                        .eq(SysUser::getUserAccount, loginDTO.getUserAccount())
        );

        R<Void> loginResult = new R<>();
        if (sysUser == null) {
            return R.fail(ResultCode.FAILED_USER_NOT_EXISTS);
        }

        if (BCryptUtils.matchesPassword(loginDTO.getPassword(),sysUser.getPassword())) {
            String token = tokenService.createToken(sysUser.getUserId(), secret, UserIdentity.ADMIN.getValue());

//            return R.ok(tokenService.createToken(sysUser.getUserId(),
//                    secret, UserIdentity.ADMIN.getValue(), sysUser.getNickName(), null));
            return R.ok(token);
        }

        return R.fail(ResultCode.FAILED_LOGIN);
    }
}
