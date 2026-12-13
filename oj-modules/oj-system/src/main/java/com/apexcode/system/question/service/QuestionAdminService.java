package com.apexcode.system.question.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.apexcode.common.core.constants.Constants;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.system.question.mapper.QuestionMapper;
import com.apexcode.system.question.model.Question;
import com.apexcode.system.question.model.QuestionDetailVO;
import com.apexcode.system.question.model.QuestionRequests.CreateQuestionRequest;
import com.apexcode.system.question.model.QuestionRequests.QuestionListQuery;
import com.apexcode.system.question.model.QuestionRequests.UpdateQuestionRequest;
import com.apexcode.system.question.model.QuestionVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.github.pagehelper.PageHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QuestionAdminService {

    private final QuestionMapper questionMapper;

    public List<QuestionVO> list(QuestionListQuery query) {
        String excludeIdStr = query.getExcludeIdStr();
        if (StrUtil.isNotEmpty(excludeIdStr)) {
            String[] excludeIdArr = excludeIdStr.split(Constants.SPLIT_SEM);
            Set<Long> excludeIdSet = Arrays.stream(excludeIdArr)
                    .map(Long::valueOf)
                    .collect(Collectors.toSet());
            query.setExcludeIdSet(excludeIdSet);
        }
        PageHelper.startPage(query.getPageNum(), query.getPageSize());
        return questionMapper.selectQuestionList(query);
    }

    public int add(CreateQuestionRequest request) {
        List<Question> questionList = questionMapper.selectList(new LambdaQueryWrapper<Question>()
                .eq(Question::getTitle, request.getTitle())
        );

        if (CollectionUtil.isNotEmpty(questionList)) {
            throw new ServiceException(ResultCode.FAILED_ALREADY_EXISTS);
        }
        Question question = new Question();
        BeanUtil.copyProperties(request, question);
        return questionMapper.insert(question);
    }

    public QuestionDetailVO detail(Long questionId) {
        Question question = questionMapper.selectById(questionId);
        if (question == null) {
            throw new ServiceException(ResultCode.FAILED_NOT_EXISTS);
        }
        QuestionDetailVO questionDetailVO = new QuestionDetailVO();
        BeanUtil.copyProperties(question, questionDetailVO);
        return questionDetailVO;
    }

    public int edit(UpdateQuestionRequest request) {
        Question oldQuestion = questionMapper.selectById(request.getQuestionId());
        if (oldQuestion == null) {
            throw new ServiceException(ResultCode.FAILED_NOT_EXISTS);
        }
        oldQuestion.setTitle(request.getTitle());
        oldQuestion.setDifficulty(request.getDifficulty());
        oldQuestion.setTimeLimit(request.getTimeLimit());
        oldQuestion.setSpaceLimit(request.getSpaceLimit());
        oldQuestion.setContent(request.getContent());
        oldQuestion.setQuestionCase(request.getQuestionCase());
        oldQuestion.setDefaultCode(request.getDefaultCode());
        oldQuestion.setMainFuc(request.getMainFuc());
        return questionMapper.updateById(oldQuestion);
    }

    @Transactional
    public int delete(Long questionId) {
        // 编排时按题目加共享锁，此处先等编排提交再检查引用。
        if (questionId == null || questionMapper.lockForDelete(questionId) == null) {
            throw new ServiceException(ResultCode.FAILED_NOT_EXISTS);
        }
        if (questionMapper.usedInCollection(questionId)) {
            throw new ServiceException(ResultCode.QUESTION_IN_COLLECTION);
        }
        return questionMapper.deleteById(questionId);
    }
}
