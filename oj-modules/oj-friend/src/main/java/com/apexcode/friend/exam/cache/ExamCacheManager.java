package com.apexcode.friend.exam.cache;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.collection.CollectionUtil;
import com.apexcode.common.core.constants.CacheConstants;
import com.apexcode.common.core.enums.ExamListType;
import com.apexcode.common.core.enums.PublicationStatus;
import com.apexcode.common.redis.service.RedisService;
import com.apexcode.friend.exam.mapper.ExamMapper;
import com.apexcode.friend.exam.mapper.ExamQuestionMapper;
import com.apexcode.friend.exam.mapper.UserExamMapper;
import com.apexcode.friend.exam.model.Exam;
import com.apexcode.friend.exam.model.ExamQuestion;
import com.apexcode.friend.exam.model.ExamRequests.ExamListQuery;
import com.apexcode.friend.exam.model.ExamVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.github.pagehelper.PageHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class ExamCacheManager {

    private final ExamMapper examMapper;
    private final RedisService redisService;
    private final UserExamMapper userExamMapper;
    private final ExamQuestionMapper examQuestionMapper;

    public Long getListSize(Integer examListType, Long userId) {
        String examListKey = getExamListKey(examListType, userId);
        return redisService.getListSize(examListKey);
    }

    public List<ExamVO> getExamVOList(ExamListQuery query, Long userId) {
        int start = (query.getPageNum() - 1) * query.getPageSize();
        int end = start + query.getPageSize() - 1; //下标需要 -1
        String examListKey = getExamListKey(query.getType(), userId);
        List<Long> examIdList = redisService.getCacheListByRange(examListKey, start, end, Long.class);
        List<ExamVO> examVOList = loadCachedDetails(examIdList);
        if (CollectionUtil.isEmpty(examVOList)) {
            examVOList = loadExamPage(query); //从数据库中获取数据
            refreshCache(query.getType(), userId);
        }
        return examVOList;
    }

    public void refreshCache(Integer examListType, Long userId) {
        List<Exam> examList = new ArrayList<>();
        if (ExamListType.UNFINISHED.getValue().equals(examListType)) {
            //查询未完赛的竞赛列表
            examList = examMapper.selectList(new LambdaQueryWrapper<Exam>()
                    .select(Exam::getExamId, Exam::getTitle, Exam::getStartTime, Exam::getEndTime)
                    .gt(Exam::getEndTime, LocalDateTime.now())
                    .eq(Exam::getStatus, PublicationStatus.PUBLISHED.code())
                    .orderByDesc(Exam::getCreateTime));
        } else if (ExamListType.HISTORY.getValue().equals(examListType)) {
            //查询历史竞赛
            examList = examMapper.selectList(new LambdaQueryWrapper<Exam>()
                    .select(Exam::getExamId, Exam::getTitle, Exam::getStartTime, Exam::getEndTime)
                    .le(Exam::getEndTime, LocalDateTime.now())
                    .eq(Exam::getStatus, PublicationStatus.PUBLISHED.code())
                    .orderByDesc(Exam::getCreateTime));
        } else if (ExamListType.MINE.getValue().equals(examListType)) {
            List<ExamVO> examVOList = userExamMapper.selectUserExamList(userId);
            examList = BeanUtil.copyToList(examVOList, Exam.class);
        }
        if (CollectionUtil.isEmpty(examList)) {
            // 没有数据时也要清掉旧列表，否则已删除/已过期的竞赛会一直留在缓存里
            redisService.deleteObject(getExamListKey(examListType, userId));
            return;
        }

        Map<String, Exam> examMap = new HashMap<>();
        List<Long> examIdList = new ArrayList<>();
        for (Exam exam : examList) {
            examMap.put(getDetailKey(exam.getExamId()), exam);
            examIdList.add(exam.getExamId());
        }
        redisService.multiSet(examMap);  //刷新详情缓存
        redisService.deleteObject(getExamListKey(examListType, userId));
        redisService.rightPushAll(getExamListKey(examListType, userId), examIdList);      //刷新列表缓存
    }

    public void addUserExamCache(Long userId, Long examId) {
        String userExamListKey = getUserExamListKey(userId);
        redisService.leftPushForList(userExamListKey, examId);
    }

    public void refreshExamQuestionCache(Long examId) {
        String listKey = getExamQuestionListKey(examId);
        redisService.deleteObject(listKey);
        List<ExamQuestion> examQuestionList = examQuestionMapper.selectList(new LambdaQueryWrapper<ExamQuestion>()
                .select(ExamQuestion::getQuestionId)
                .eq(ExamQuestion::getExamId, examId).orderByAsc(ExamQuestion::getQuestionOrder));

        if (CollectionUtil.isEmpty(examQuestionList)) {
            return;
        }
        List<Long> questionIdList = examQuestionList.stream().map(ExamQuestion::getQuestionId).toList();
        redisService.rightPushAll(listKey, questionIdList);
    }

    private List<ExamVO> loadExamPage(ExamListQuery query) {
        PageHelper.startPage(query.getPageNum(), query.getPageSize());
        return examMapper.selectExamList(query);
    }

    // 缺少任一详情时整页回源，避免缓存部分缺失导致列表少项。
    private List<ExamVO> loadCachedDetails(List<Long> examIdList) {
        if (CollectionUtil.isEmpty(examIdList)) {
            return null;
        }
        List<String> detailKeyList = new ArrayList<>();
        for (Long examId : examIdList) {
            detailKeyList.add(getDetailKey(examId));
        }
        List<ExamVO> examVOList = redisService.multiGet(detailKeyList, ExamVO.class);
        CollUtil.removeNull(examVOList);
        if (CollectionUtil.isEmpty(examVOList) || examVOList.size() != examIdList.size()) {
            return null;
        }
        return examVOList;
    }

    private String getExamListKey(Integer examListType, Long userId) {
        if (ExamListType.UNFINISHED.getValue().equals(examListType)) {
            return CacheConstants.EXAM_UNFINISHED_LIST;
        } else if (ExamListType.HISTORY.getValue().equals(examListType)) {
            return CacheConstants.EXAM_HISTORY_LIST;
        } else {
            return CacheConstants.USER_EXAM_LIST + userId;
        }
    }

    private String getDetailKey(Long examId) {
        return CacheConstants.EXAM_DETAIL + examId;
    }

    private String getUserExamListKey(Long userId) {
        return CacheConstants.USER_EXAM_LIST + userId;
    }

    private String getExamQuestionListKey(Long examId) {
        return CacheConstants.EXAM_QUESTION_LIST + examId;
    }

    public Long getFirstQuestion(Long examId) {
        String examQuestionListKey = getExamQuestionListKey(examId);
        return redisService.indexForList(examQuestionListKey, 0, Long.class);
    }

    public Long getExamQuestionListSize(Long examId) {
        String examQuestionListKey = getExamQuestionListKey(examId);
        return redisService.getListSize(examQuestionListKey);
    }
}
