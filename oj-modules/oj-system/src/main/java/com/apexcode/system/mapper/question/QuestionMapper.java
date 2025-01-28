package com.apexcode.system.mapper.question;

import com.apexcode.system.domain.question.Question;
import com.apexcode.system.domain.question.dto.QuestionQueryDTO;
import com.apexcode.system.domain.question.vo.QuestionVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import java.util.List;

/**
 * @ClassName QuestionMapper
 * @Description
 * @Author ZJX
 * @Date 2025/1/28 12:14
 * @Version 1.0
 **/
public interface QuestionMapper extends BaseMapper<Question> {
    List<QuestionVO> selectQuestionList(QuestionQueryDTO questionQueryDTO);
}
