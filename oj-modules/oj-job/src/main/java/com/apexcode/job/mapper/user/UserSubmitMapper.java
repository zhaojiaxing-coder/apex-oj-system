package com.apexcode.job.mapper.user;

import com.apexcode.job.domain.user.UserScore;
import com.apexcode.job.domain.user.UserSubmit;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import java.util.List;
import java.util.Set;

public interface UserSubmitMapper extends BaseMapper<UserSubmit> {

//    where examId in(1,2,3)
    List<UserScore> selectUserScoreList(Set<Long> examIdSet);

    List<Long> selectHostQuestionList();
}
