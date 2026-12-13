package com.apexcode.system.exam.mapper;

import com.apexcode.system.exam.model.ExamQuestion;
import com.apexcode.system.question.model.QuestionVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import java.util.List;

public interface ExamQuestionMapper extends BaseMapper<ExamQuestion> {

    List<QuestionVO> selectExamQuestionList(Long examId);
}
