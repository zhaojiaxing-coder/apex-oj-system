package com.apexcode.friend.user.service;

import cn.hutool.core.util.StrUtil;
import com.apexcode.common.core.constants.Constants;
import com.apexcode.common.core.constants.HttpConstants;
import com.apexcode.common.core.domain.LoginUser;
import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.domain.vo.LoginUserVO;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.core.enums.UserIdentity;
import com.apexcode.common.core.enums.UserStatus;
import com.apexcode.common.core.utils.ThreadLocalUtil;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.common.security.service.TokenService;
import com.apexcode.friend.user.cache.UserCacheManager;
import com.apexcode.friend.user.mapper.UserMapper;
import com.apexcode.friend.user.model.User;
import com.apexcode.friend.user.model.UserRequests.PhoneCodeRequest;
import com.apexcode.friend.user.model.UserRequests.UpdateProfileRequest;
import com.apexcode.friend.user.model.UserVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserAccountService {

    private final UserMapper userMapper;
    private final TokenService tokenService;
    private final UserCacheManager userCacheManager;
    private final PhoneVerificationService verification;

    @Value("${jwt.secret}")
    private String secret;

    @Value("${file.oss.downloadUrl}")
    private String downloadUrl;

    public boolean sendCode(PhoneCodeRequest request) {
        return verification.sendCode(request);
    }

    public String codeLogin(String phone, String code) {
        verification.checkCode(phone, code);
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getPhone, phone));
        if (user == null) {
            user = registerUser(phone);
        }
        return tokenService.createToken(user.getUserId(), secret, UserIdentity.ORDINARY.getValue(), user.getNickName(), user.getHeadImage());

    }

    public boolean logout(String token) {
        if (StrUtil.isNotEmpty(token) && token.startsWith(HttpConstants.PREFIX)) {
            token = token.replaceFirst(HttpConstants.PREFIX, StrUtil.EMPTY);
        }
        return tokenService.deleteLoginUser(token, secret);
    }

    public R<LoginUserVO> info(String token) {
        if (StrUtil.isNotEmpty(token) && token.startsWith(HttpConstants.PREFIX)) {
            token = token.replaceFirst(HttpConstants.PREFIX, StrUtil.EMPTY);
        }
        LoginUser loginUser = tokenService.getLoginUser(token, secret);
        if (loginUser == null) {
            return R.fail();
        }
        LoginUserVO loginUserVO = new LoginUserVO();
        loginUserVO.setNickName(loginUser.getNickName());
        if (StrUtil.isNotEmpty(loginUser.getHeadImage())) {
            loginUserVO.setHeadImage(downloadUrl + loginUser.getHeadImage());
        }
        return R.ok(loginUserVO);
    }

    public UserVO detail() {
        Long userId = currentUserId();
        UserVO userVO = userCacheManager.getUserById(userId);
        if (userVO == null) {
            throw new ServiceException(ResultCode.FAILED_USER_NOT_EXISTS);
        }
        if (StrUtil.isNotEmpty(userVO.getHeadImage())) {
            userVO.setHeadImage(downloadUrl + userVO.getHeadImage());
        }
        return userVO;
    }

    public int updateHeadImage(String headImage) {
        User user = currentUser();
        user.setHeadImage(headImage);

        return saveProfile(user);
    }

    public int edit(UpdateProfileRequest request) {
        User user = currentUser();
        user.setNickName(request.getNickName());
        user.setSex(request.getSex());
        user.setSchoolName(request.getSchoolName());
        user.setMajorName(request.getMajorName());
        user.setPhone(request.getPhone());
        user.setEmail(request.getEmail());
        user.setWechat(request.getWechat());
        user.setIntroduce(request.getIntroduce());

        return saveProfile(user);
    }

    private Long currentUserId() {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        if (userId == null) {
            throw new ServiceException(ResultCode.FAILED_USER_NOT_EXISTS);
        }
        return userId;
    }

    private User currentUser() {
        Long userId = currentUserId();
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new ServiceException(ResultCode.FAILED_USER_NOT_EXISTS);
        }
        return user;
    }

    private int saveProfile(User user) {
        userCacheManager.refreshUser(user);
        tokenService.refreshLoginUser(user.getNickName(), user.getHeadImage(),
                ThreadLocalUtil.get(Constants.USER_KEY, String.class));
        return userMapper.updateById(user);
    }

    @NotNull
    private User registerUser(String phone) {
        User user = new User();
        user.setPhone(phone);
        user.setStatus(UserStatus.ACTIVE.getValue());
        user.setCreateBy(Constants.SYSTEM_USER_ID);
        userMapper.insert(user);
        return user;
    }
}
