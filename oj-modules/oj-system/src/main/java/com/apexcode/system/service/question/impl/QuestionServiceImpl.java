package com.apexcode.system.service.question.impl;

import com.apexcode.system.domain.question.dto.QuestionQueryDTO;
import com.apexcode.system.domain.question.vo.QuestionVO;
import com.apexcode.system.mapper.question.QuestionMapper;
import com.apexcode.system.service.question.IQuestionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @ClassName IQuestionServiceImpl
 * @Description
 * @Author ZJX
 * @Date 2025/1/27 10:34
 * @Version 1.0
 **/
@Service
@Slf4j
public class QuestionServiceImpl implements IQuestionService {

    @Autowired
    private QuestionMapper questionMapper;

    @Override
    public List<QuestionVO> list(QuestionQueryDTO questionQueryDTO) {
        return List.of();
    }
}
