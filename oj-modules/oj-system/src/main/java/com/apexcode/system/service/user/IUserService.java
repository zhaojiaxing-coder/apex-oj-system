package com.apexcode.system.service.user;

import com.apexcode.system.domain.user.dto.UserDTO;
import com.apexcode.system.domain.user.dto.UserQueryDTO;
import com.apexcode.system.domain.user.vo.UserVO;

import java.util.List;

/**
 * @ClassName IUserService
 * @Description
 * @Author ZJX
 * @Date 2025/2/3 17:13
 * @Version 1.0
 **/
public interface IUserService {
    List<UserVO> list(UserQueryDTO userQueryDTO);

    int updateStatus(UserDTO userDTO);

}
