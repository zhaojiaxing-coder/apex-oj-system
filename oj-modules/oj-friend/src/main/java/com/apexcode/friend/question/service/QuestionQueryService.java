package com.apexcode.friend.question.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.StrUtil;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.friend.domain.question.es.QuestionES;
import com.apexcode.friend.question.cache.QuestionCacheManager;
import com.apexcode.friend.question.mapper.QuestionMapper;
import com.apexcode.friend.question.model.Question;
import com.apexcode.friend.question.model.QuestionSearchQuery;
import com.apexcode.friend.question.model.QuestionVO;
import com.apexcode.friend.question.model.QuestionVO.QuestionDetailVO;
import com.apexcode.friend.question.search.QuestionSearchRepository;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class QuestionQueryService {
    private final QuestionSearchRepository searchRepository;
    private final QuestionMapper questionMapper;
    private final QuestionCacheManager questionCacheManager;

    public TableDataInfo list(QuestionSearchQuery query) {
        long count = searchRepository.count();
        if (count <= 0) {
            refreshQuestion();
        }
        Sort createTime = Sort.by(Sort.Direction.DESC, "createTime");
        Pageable pageable = PageRequest.of(query.getPageNum() - 1, query.getPageSize(), createTime);
        Integer difficulty = query.getDifficulty();
        String keyword = query.getKeyword();
        Page<QuestionES> questionESPage;
        if (difficulty == null && StrUtil.isEmpty(keyword)) {
            questionESPage = searchRepository.findAll(pageable);
        } else if (StrUtil.isEmpty(keyword)) {
            questionESPage = searchRepository.findQuestionByDifficulty(difficulty, pageable);
        } else if (difficulty == null) {
            questionESPage = searchRepository.findByTitleOrContent(keyword, keyword, pageable);
        } else {
            questionESPage = searchRepository.findByTitleOrContentAndDifficulty(keyword, keyword, difficulty, pageable);
        }
        long totalElements = questionESPage.getTotalElements();
        if (totalElements <= 0) {
            return TableDataInfo.empty();
        }

        List<QuestionES> contentList = questionESPage.getContent();
        List<QuestionVO> questionVOList = BeanUtil.copyToList(contentList, QuestionVO.class);
        return TableDataInfo.success(questionVOList, totalElements);
    }

    public QuestionDetailVO detail(Long questionId) {
        QuestionES questionES = searchRepository.findById(questionId).orElse(null);
        if (questionES != null) {
            return BeanUtil.copyProperties(questionES, QuestionDetailVO.class);
        }
        Question question = questionMapper.selectById(questionId);
        if (question == null) {
            return null;
        }

        refreshQuestion();
        return BeanUtil.copyProperties(question, QuestionDetailVO.class);
    }

    public String preQuestion(Long questionId) {
        ensureQuestionListCached();
        return questionCacheManager.preQuestion(questionId).toString();
    }

    public String nextQuestion(Long questionId) {
        ensureQuestionListCached();
        return questionCacheManager.nextQuestion(questionId).toString();
    }

    private void ensureQuestionListCached() {
        Long listSize = questionCacheManager.getListSize();
        if (listSize == null || listSize <= 0) {
            questionCacheManager.refreshCache();
        }
    }

    private void refreshQuestion() {
        List<Question> questions = questionMapper.selectList(new LambdaQueryWrapper<Question>());
        if (CollectionUtil.isEmpty(questions)) {
            return;
        }

        List<QuestionES> questionES = BeanUtil.copyToList(questions, QuestionES.class);
        searchRepository.saveAll(questionES);
    }
}
