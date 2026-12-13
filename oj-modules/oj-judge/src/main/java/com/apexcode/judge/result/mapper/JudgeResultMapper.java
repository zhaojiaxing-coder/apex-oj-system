package com.apexcode.judge.result.mapper;

import com.apexcode.judge.result.model.UserSubmit;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

public interface JudgeResultMapper extends BaseMapper<UserSubmit> {
    void saveLatest(UserSubmit submit);

    void updateSubmission(UserSubmit submit);
}
