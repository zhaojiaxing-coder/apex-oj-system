package com.apexcode.system.auth.service;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.apexcode.common.core.constants.Constants;
import com.apexcode.common.core.constants.HttpConstants;
import com.apexcode.common.core.domain.LoginUser;
import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.domain.vo.LoginUserVO;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.core.enums.UserIdentity;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.common.security.service.TokenService;
import com.apexcode.system.auth.mapper.SysUserMapper;
import com.apexcode.system.auth.model.AdminRequests.CreateAdminRequest;
import com.apexcode.system.auth.model.SysUser;
import com.apexcode.system.auth.support.BCryptUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RefreshScope
@RequiredArgsConstructor
public class AdminAccountService {
    @Value("${jwt.secret}")
    private String secret;

    private final SysUserMapper sysUserMapper;
    private final TokenService tokenService;

    public R<String> login(String userAccount, String password) {
        LambdaQueryWrapper<SysUser> queryWrapper = new LambdaQueryWrapper<>();
        SysUser sysUser = sysUserMapper.selectOne(queryWrapper
                .select(SysUser::getUserId, SysUser::getPassword, SysUser::getNickName)
                .eq(SysUser::getUserAccount, userAccount));
        if (sysUser == null) {
            return R.fail(ResultCode.FAILED_USER_NOT_EXISTS);
        }
        if (BCryptUtils.matchesPassword(password, sysUser.getPassword())) {
            return R.ok(tokenService.createToken(sysUser.getUserId(),
                    secret, UserIdentity.ADMIN.getValue(), sysUser.getNickName()));
        }
        return R.fail(ResultCode.FAILED_LOGIN);
    }

    public boolean logout(String token) {
        if (StrUtil.isNotEmpty(token) && token.startsWith(HttpConstants.PREFIX)) {
            token = token.replaceFirst(HttpConstants.PREFIX, StrUtil.EMPTY);
        }
        return tokenService.deleteLoginUser(token, secret);
    }

    public R<LoginUserVO> info(String token) {
        LoginUser loginUser = tokenService.getLoginUser(token, secret);
        if (loginUser == null) {
            return R.fail();
        }
        LoginUserVO loginUserVO = new LoginUserVO();
        loginUserVO.setNickName(loginUser.getNickName());
        return R.ok(loginUserVO);
    }

    public int add(CreateAdminRequest request) {
        List<SysUser> sysUserList = sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUserAccount, request.getUserAccount()));

        if (CollectionUtil.isNotEmpty(sysUserList)) {
            throw new ServiceException(ResultCode.FAILED_USER_EXISTS);
        }

        SysUser sysUser = new SysUser();
        sysUser.setUserAccount(request.getUserAccount());
        sysUser.setPassword(BCryptUtils.encryptPassword(request.getPassword()));
        sysUser.setCreateBy(Constants.SYSTEM_USER_ID);
        return sysUserMapper.insert(sysUser);
    }
}
