package com.apexcode.friend.service.user.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.apexcode.common.core.constants.CacheConstants;
import com.apexcode.common.core.constants.Constants;
import com.apexcode.common.core.domain.PageQueryDTO;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.common.core.enums.ExamListType;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.core.utils.ThreadLocalUtil;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.friend.domain.exam.Exam;
import com.apexcode.friend.domain.exam.UserExam;
import com.apexcode.friend.domain.exam.dto.ExamQueryDTO;
import com.apexcode.friend.domain.exam.vo.ExamRankVO;
import com.apexcode.friend.domain.exam.vo.ExamVO;
import com.apexcode.friend.manager.ExamCacheManager;
import com.apexcode.friend.mapper.exam.ExamMapper;
import com.apexcode.friend.mapper.user.UserExamMapper;
import com.apexcode.friend.service.user.IUserExamService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @ClassName UserExamServiceImpl
 * @Description
 * @Author ZJX
 * @Date 2025/3/19 21:16
 * @Version 1.0
 **/
@Service
public class UserExamServiceImpl implements IUserExamService {


    @Autowired
    private ExamMapper examMapper;

    @Autowired
    private UserExamMapper userExamMapper;

    @Autowired
    private ExamCacheManager examCacheManager;

    @Override
    public int enter(String token, Long examId) {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        if (examId == null || userId == null) {
            throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        }
        Exam exam = examMapper.selectById(examId);
        if (exam == null || !Constants.TRUE.equals(exam.getStatus())) {
            throw new ServiceException(ResultCode.FAILED_NOT_EXISTS) ;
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

    @Override
    public List<ExamRankVO> rank(Long examId, PageQueryDTO page) {
        PageHelper.startPage(page.getPageNum(), page.getPageSize());
        return userExamMapper.selectExamRankList(examId);
    }

    //先查询缓存（u:e:l:用户id）  如果缓存能够查询到
    //如果查询不到   数据库当中再去查询  并且将数据库中的数据同步给redis
    @Override
    public TableDataInfo list(ExamQueryDTO examQueryDTO) {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        examQueryDTO.setType(ExamListType.USER_EXAM_LIST.getValue());
        Long total = examCacheManager.getListSize(ExamListType.USER_EXAM_LIST.getValue(), userId);
        List<ExamVO> examVOList;
        if (total == null || total <= 0) {
            //从数据库中查询我的竞赛列表
            PageHelper.startPage(examQueryDTO.getPageNum(), examQueryDTO.getPageSize());
            examVOList = userExamMapper.selectUserExamList(userId);
            examCacheManager.refreshCache(ExamListType.USER_EXAM_LIST.getValue(), userId);
            total = new PageInfo<>(examVOList).getTotal();
        } else {
            examVOList = examCacheManager.getExamVOList(examQueryDTO, userId);
            total = examCacheManager.getListSize(examQueryDTO.getType(), userId);
        }
        if (CollectionUtil.isEmpty(examVOList)) {
            return TableDataInfo.empty();
        }
        return TableDataInfo.success(examVOList, total);
    }
}
