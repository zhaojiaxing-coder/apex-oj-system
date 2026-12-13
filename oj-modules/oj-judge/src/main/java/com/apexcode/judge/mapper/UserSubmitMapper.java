package com.apexcode.judge.mapper;

import com.apexcode.judge.domain.UserSubmit;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;


public interface UserSubmitMapper extends BaseMapper<UserSubmit> {
    void saveLatest(UserSubmit submit);

    void updateSubmission(UserSubmit submit);

}
