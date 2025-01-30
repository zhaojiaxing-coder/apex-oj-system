package com.apexcode.system.mapper.exam;

import com.apexcode.system.domain.exam.ExamQuestion;
import com.apexcode.system.domain.question.vo.QuestionVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;


import java.util.List;

public interface ExamQuestionMapper extends BaseMapper<ExamQuestion> {

    List<QuestionVO> selectExamQuestionList(Long examId);

}
