package com.apexcode.job.mapper.user;

import com.apexcode.job.domain.user.UserExam;
import com.apexcode.job.domain.user.UserScore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;


import java.util.List;


public interface UserExamMapper extends BaseMapper<UserExam> {

    void updateUserScoreAndRank(List<UserScore> userScoreList);
}
