package com.apexcode.system.service.impl;

import cn.hutool.core.lang.UUID;
import com.apexcode.common.core.domain.R;

import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.redis.service.RedisService;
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
    private RedisService redisService;

    @Override
    public R<String> login(LoginDTO loginDTO) {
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
            Map<String,Object> claims = new HashMap<>();
            claims.put("userId",sysUser.getUserId());
            String token = JwtUtils.createToken(claims,secret);

            String userUUID = UUID.fastUUID().toString();
            String key = "LoginToken" + userUUID;
            LoginUser loginUser = new LoginUser();
            loginUser.setIdentity(2);
            redisService.setCacheObject(key,loginUser,720L, TimeUnit.MINUTES);

//            return R.ok(tokenService.createToken(sysUser.getUserId(),
//                    secret, UserIdentity.ADMIN.getValue(), sysUser.getNickName(), null));
            return R.ok(token);
        }

        return R.fail(ResultCode.FAILED_LOGIN);
    }
}
