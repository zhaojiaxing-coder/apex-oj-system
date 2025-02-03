package com.apexcode.system.mapper.user;

import com.apexcode.system.domain.user.User;
import com.apexcode.system.domain.user.dto.UserQueryDTO;
import com.apexcode.system.domain.user.vo.UserVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;


import java.util.List;

public interface UserMapper extends BaseMapper<User> {
    List<UserVO> selectUserList(UserQueryDTO userQueryDTO);
}
