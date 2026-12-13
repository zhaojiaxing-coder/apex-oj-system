package com.apexcode.job.exam.mapper;

import com.apexcode.job.exam.model.ExamStanding;
import com.apexcode.job.exam.model.UserSubmit;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import java.util.List;

public interface ExamScoreMapper extends BaseMapper<UserSubmit> {

    List<ExamStanding> selectUserScoreList(Long examId);

    List<Long> selectHostQuestionList();
}
