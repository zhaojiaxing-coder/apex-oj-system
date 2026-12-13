package com.apexcode.friend.exam.service;

import cn.hutool.core.collection.CollectionUtil;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.friend.exam.cache.ExamCacheManager;
import com.apexcode.friend.exam.mapper.ExamMapper;
import com.apexcode.friend.exam.model.ExamRequests.ExamListQuery;
import com.apexcode.friend.exam.model.ExamVO;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ExamQueryService {

    private final ExamMapper examMapper;
    private final ExamCacheManager examCacheManager;

    public List<ExamVO> list(ExamListQuery query) {
        PageHelper.startPage(query.getPageNum(), query.getPageSize());
        return examMapper.selectExamList(query);
    }

    public TableDataInfo redisList(ExamListQuery query) {
        Long total = examCacheManager.getListSize(query.getType(), null);
        List<ExamVO> examVOList;
        if (total == null || total <= 0) {
            examVOList = list(query);
            examCacheManager.refreshCache(query.getType(), null);
            total = new PageInfo<>(examVOList).getTotal();
        } else {
            examVOList = examCacheManager.getExamVOList(query, null);
            total = examCacheManager.getListSize(query.getType(), null);
        }
        if (CollectionUtil.isEmpty(examVOList)) {
            return TableDataInfo.empty();
        }
        return TableDataInfo.success(examVOList, total);
    }

    public String getFirstQuestion(Long examId) {
        checkAndRefresh(examId);
        return examCacheManager.getFirstQuestion(examId).toString();
    }

    private void checkAndRefresh(Long examId) {
        Long listSize = examCacheManager.getExamQuestionListSize(examId);
        if (listSize == null || listSize <= 0) {
            examCacheManager.refreshExamQuestionCache(examId);
        }
    }
}
