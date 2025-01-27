package com.apexcode.system.service.question.impl;

import com.apexcode.system.domain.question.dto.QuestionQueryDTO;
import com.apexcode.system.domain.question.vo.QuestionVO;
import com.apexcode.system.service.question.IQuestionService;

import java.util.List;

/**
 * @ClassName IQuestionServiceImpl
 * @Description
 * @Author ZJX
 * @Date 2025/1/27 10:34
 * @Version 1.0
 **/
public class IQuestionServiceImpl implements IQuestionService {
    @Override
    public List<QuestionVO> list(QuestionQueryDTO questionQueryDTO) {
        return List.of();
    }
}
