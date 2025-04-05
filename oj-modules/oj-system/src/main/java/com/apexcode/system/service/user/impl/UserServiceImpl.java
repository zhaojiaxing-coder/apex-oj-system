package com.apexcode.system.service.user.impl;

import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.system.domain.user.User;
import com.apexcode.system.domain.user.dto.UserDTO;
import com.apexcode.system.domain.user.dto.UserQueryDTO;
import com.apexcode.system.domain.user.vo.UserVO;
import com.apexcode.system.manager.UserCacheManager;
import com.apexcode.system.mapper.user.UserMapper;
import com.apexcode.system.service.user.IUserService;
import com.github.pagehelper.PageHelper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @ClassName UserServiceImpl
 * @Description
 * @Author ZJX
 * @Date 2025/2/3 17:14
 * @Version 1.0
 **/

@Service
public class UserServiceImpl implements IUserService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private UserCacheManager userCacheManager;

    @Override
    public List<UserVO> list(UserQueryDTO userQueryDTO) {
        PageHelper.startPage(userQueryDTO.getPageNum(), userQueryDTO.getPageSize());
        return userMapper.selectUserList(userQueryDTO);
    }


    @Override
    public int updateStatus(UserDTO userDTO) {
        User user = userMapper.selectById(userDTO.getUserId());
        if (user == null) {
            throw new ServiceException(ResultCode.FAILED_USER_NOT_EXISTS);
        }
        user.setStatus(userDTO.getStatus());
        userCacheManager.updateStatus(user.getUserId(), userDTO.getStatus());
        return userMapper.updateById(user);
    }
}
