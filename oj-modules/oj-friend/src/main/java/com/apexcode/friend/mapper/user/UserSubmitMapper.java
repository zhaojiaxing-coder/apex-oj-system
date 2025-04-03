package com.apexcode.friend.mapper.user;

import com.apexcode.friend.domain.user.UserSubmit;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * @ClassName UserSubmitMapper
 * @Description
 * @Author ZJX
 * @Date 2025/4/3 19:24
 * @Version 1.0
 **/
public interface UserSubmitMapper extends BaseMapper<UserSubmit> {
    UserSubmit selectCurrentUserSubmit(Long userId, Long examId, Long questionId, String currentTime);
}


