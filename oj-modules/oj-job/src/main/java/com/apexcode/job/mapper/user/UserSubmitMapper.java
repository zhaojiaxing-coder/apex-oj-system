package com.apexcode.job.mapper.user;

import com.apexcode.job.domain.user.UserScore;
import com.apexcode.job.domain.user.UserSubmit;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.List;

public interface UserSubmitMapper extends BaseMapper<UserSubmit> {

    List<UserScore> selectUserScoreList(Long examId);

    List<Long> selectHostQuestionList();
}
