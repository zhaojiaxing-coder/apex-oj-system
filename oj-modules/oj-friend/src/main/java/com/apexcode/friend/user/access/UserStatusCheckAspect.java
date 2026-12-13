package com.apexcode.friend.user.access;

import com.apexcode.common.core.constants.Constants;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.core.enums.UserStatus;
import com.apexcode.common.core.utils.ThreadLocalUtil;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.friend.user.cache.UserCacheManager;
import com.apexcode.friend.user.model.UserVO;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.springframework.stereotype.Component;

@Aspect
@Component
@RequiredArgsConstructor
public class UserStatusCheckAspect {

    private final UserCacheManager userCacheManager;

    @Before(value = "@annotation(com.apexcode.friend.user.access.CheckUserStatus)")
    public void before(JoinPoint point) {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        UserVO user = userCacheManager.getUserById(userId);
        if (user == null) {
            throw new ServiceException(ResultCode.FAILED_USER_NOT_EXISTS);
        }
        if (UserStatus.BLOCKED.getValue().equals(user.getStatus())) {
            throw new ServiceException(ResultCode.FAILED_USER_BANNED);
        }
    }
}
