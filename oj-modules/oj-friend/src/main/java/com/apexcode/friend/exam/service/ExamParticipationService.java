package com.apexcode.friend.exam.service;

import cn.hutool.core.collection.CollectionUtil;
import com.apexcode.common.core.constants.Constants;
import com.apexcode.common.core.domain.PageQueryDTO;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.common.core.enums.ExamListType;
import com.apexcode.common.core.enums.PublicationStatus;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.core.utils.ThreadLocalUtil;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.friend.exam.cache.ExamCacheManager;
import com.apexcode.friend.exam.mapper.ExamMapper;
import com.apexcode.friend.exam.mapper.UserExamMapper;
import com.apexcode.friend.exam.model.Exam;
import com.apexcode.friend.exam.model.ExamRankVO;
import com.apexcode.friend.exam.model.ExamRequests.ExamListQuery;
import com.apexcode.friend.exam.model.ExamVO;
import com.apexcode.friend.exam.model.UserExam;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ExamParticipationService {

    private final ExamMapper examMapper;
    private final UserExamMapper userExamMapper;
    private final ExamCacheManager examCacheManager;

    public int enter(String token, Long examId) {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        if (examId == null || userId == null) {
            throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        }
        Exam exam = examMapper.selectById(examId);
        if (exam == null || !PublicationStatus.PUBLISHED.matches(exam.getStatus())) {
            throw new ServiceException(ResultCode.FAILED_NOT_EXISTS);
        }
        if (!exam.getStartTime().isAfter(LocalDateTime.now())) {
            throw new ServiceException(ResultCode.EXAM_STARTED);
        }

        UserExam userExam = userExamMapper.selectOne(new LambdaQueryWrapper<UserExam>()
                .eq(UserExam::getExamId, examId)
                .eq(UserExam::getUserId, userId));
        if (userExam != null) {
            throw new ServiceException(ResultCode.USER_EXAM_HAS_ENTER);
        }

        userExam = new UserExam();
        userExam.setExamId(examId);
        userExam.setUserId(userId);
        int inserted;
        try {
            inserted = userExamMapper.insert(userExam);
        } catch (DuplicateKeyException e) {
            throw new ServiceException(ResultCode.USER_EXAM_HAS_ENTER);
        }
        if (inserted > 0) {
            examCacheManager.addUserExamCache(userId, examId);
        }
        return inserted;
    }

    public List<ExamRankVO> rank(Long examId, PageQueryDTO page) {
        PageHelper.startPage(page.getPageNum(), page.getPageSize());
        return userExamMapper.selectExamRankList(examId);
    }

    public TableDataInfo list(ExamListQuery query) {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        query.setType(ExamListType.MINE.getValue());
        Long total = examCacheManager.getListSize(ExamListType.MINE.getValue(), userId);
        List<ExamVO> examVOList;
        if (total == null || total <= 0) {
            //从数据库中查询我的竞赛列表
            PageHelper.startPage(query.getPageNum(), query.getPageSize());
            examVOList = userExamMapper.selectUserExamList(userId);
            examCacheManager.refreshCache(ExamListType.MINE.getValue(), userId);
            total = new PageInfo<>(examVOList).getTotal();
        } else {
            examVOList = examCacheManager.getExamVOList(query, userId);
            total = examCacheManager.getListSize(query.getType(), userId);
        }
        if (CollectionUtil.isEmpty(examVOList)) {
            return TableDataInfo.empty();
        }
        return TableDataInfo.success(examVOList, total);
    }
}
