package com.apexcode.friend.mapper.user;

import com.apexcode.friend.domain.user.User;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * @ClassName UserMapper
 * @Description
 * @Author ZJX
 * @Date 2025/2/4 15:18
 * @Version 1.0
 **/
@Mapper
public interface UserMapper extends BaseMapper<User> {
}
