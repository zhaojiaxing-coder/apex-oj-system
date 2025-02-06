package com.apexcode.friend.mapper.user;

import com.apexcode.friend.domain.exam.UserExam;
import com.apexcode.friend.domain.exam.vo.ExamRankVO;
import com.apexcode.friend.domain.exam.vo.ExamVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;


import java.util.List;


public interface UserExamMapper extends BaseMapper<UserExam> {

    List<ExamVO> selectUserExamList(Long userId);

    List<ExamRankVO> selectExamRankList(Long examId);

}