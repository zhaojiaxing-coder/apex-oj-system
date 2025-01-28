package com.apexcode.system.service.question.impl;

import cn.hutool.core.util.StrUtil;
import com.apexcode.common.core.constants.Constants;
import com.apexcode.system.domain.question.dto.QuestionQueryDTO;
import com.apexcode.system.domain.question.vo.QuestionVO;
import com.apexcode.system.mapper.question.QuestionMapper;
import com.apexcode.system.service.question.IQuestionService;
import com.github.pagehelper.PageHelper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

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
//        String excludeIdStr = questionQueryDTO.getExcludeIdStr();
//        if (StrUtil.isNotEmpty(excludeIdStr)) {
//            String[] excludeIdArr = excludeIdStr.split(Constants.SPLIT_SEM);
//            Set<Long> excludeIdSet = Arrays.stream(excludeIdArr)
//                    .map(Long::valueOf)
//                    .collect(Collectors.toSet());
//            questionQueryDTO.setExcludeIdSet(excludeIdSet);
//        }
        PageHelper.startPage(questionQueryDTO.getPageNum(), questionQueryDTO.getPageSize());
        return questionMapper.selectQuestionList(questionQueryDTO);
    }
}
