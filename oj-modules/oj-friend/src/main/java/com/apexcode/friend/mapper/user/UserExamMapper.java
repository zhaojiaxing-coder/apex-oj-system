package com.apexcode.friend.mapper.user;

import com.apexcode.friend.domain.exam.UserExam;
import com.apexcode.friend.domain.exam.vo.ExamRankVO;
import com.apexcode.friend.domain.exam.vo.ExamVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;


import java.util.List;

@Mapper
public interface UserExamMapper extends BaseMapper<UserExam> {

    List<ExamVO> selectUserExamList(Long userId);

    List<ExamRankVO> selectExamRankList(Long examId);

}