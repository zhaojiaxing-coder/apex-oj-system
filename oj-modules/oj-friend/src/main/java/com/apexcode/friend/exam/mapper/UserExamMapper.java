package com.apexcode.friend.exam.mapper;

import com.apexcode.friend.exam.model.ExamRankVO;
import com.apexcode.friend.exam.model.ExamVO;
import com.apexcode.friend.exam.model.UserExam;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface UserExamMapper extends BaseMapper<UserExam> {

    List<ExamVO> selectUserExamList(Long userId);

    List<ExamRankVO> selectExamRankList(Long examId);
}
