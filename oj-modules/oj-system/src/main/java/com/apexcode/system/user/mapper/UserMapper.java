package com.apexcode.system.user.mapper;

import com.apexcode.system.user.model.User;
import com.apexcode.system.user.model.UserRequests.UserListQuery;
import com.apexcode.system.user.model.UserVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import java.util.List;

public interface UserMapper extends BaseMapper<User> {
    List<UserVO> selectUserList(UserListQuery userQueryDTO);
}
