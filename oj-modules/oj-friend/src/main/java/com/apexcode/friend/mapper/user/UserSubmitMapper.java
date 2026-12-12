package com.apexcode.friend.mapper.user;

import com.apexcode.friend.domain.user.UserSubmit;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

/**
 * @ClassName UserSubmitMapper
 * @Description
 * @Author ZJX
 * @Date 2025/4/3 19:24
 * @Version 1.0
 **/
public interface UserSubmitMapper extends BaseMapper<UserSubmit> {
    boolean canSubmit(@Param("userId") Long userId, @Param("examId") Long examId,
                      @Param("questionId") Long questionId);

    UserSubmit selectCurrentUserSubmit(@Param("userId") Long userId, @Param("examId") Long examId,
                      @Param("questionId") Long questionId, @Param("currentTime") String currentTime);
}


