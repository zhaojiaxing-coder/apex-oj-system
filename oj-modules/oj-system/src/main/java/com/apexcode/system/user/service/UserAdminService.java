package com.apexcode.system.user.service;

import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.system.user.cache.UserCacheManager;
import com.apexcode.system.user.mapper.UserMapper;
import com.apexcode.system.user.model.User;
import com.apexcode.system.user.model.UserRequests.ChangeUserStatusRequest;
import com.apexcode.system.user.model.UserRequests.UserListQuery;
import com.apexcode.system.user.model.UserVO;
import com.github.pagehelper.PageHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserAdminService {

    private final UserMapper userMapper;
    private final UserCacheManager userCacheManager;

    public List<UserVO> list(UserListQuery query) {
        PageHelper.startPage(query.getPageNum(), query.getPageSize());
        return userMapper.selectUserList(query);
    }

    public int updateStatus(ChangeUserStatusRequest request) {
        User user = userMapper.selectById(request.getUserId());
        if (user == null) {
            throw new ServiceException(ResultCode.FAILED_USER_NOT_EXISTS);
        }
        user.setStatus(request.getStatus());
        userCacheManager.updateStatus(user.getUserId(), request.getStatus());
        return userMapper.updateById(user);
    }
}
