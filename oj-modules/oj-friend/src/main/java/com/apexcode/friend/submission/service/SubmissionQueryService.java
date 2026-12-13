package com.apexcode.friend.submission.service;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.apexcode.api.domain.UserExeResult;
import com.apexcode.api.domain.vo.UserQuestionResultVO;
import com.apexcode.common.core.constants.Constants;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.core.enums.SubmissionPassStatus;
import com.apexcode.common.core.utils.ThreadLocalUtil;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.friend.submission.mapper.SubmissionMapper;
import com.apexcode.friend.submission.model.SubmissionHistoryVO;
import com.apexcode.friend.submission.model.SubmissionHistoryVO.SubmissionDetailVO;
import com.apexcode.friend.submission.model.SubmissionRequests.SubmissionHistoryQuery;
import com.apexcode.friend.submission.model.UserSubmit;
import com.github.pagehelper.PageHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SubmissionQueryService {
    private final SubmissionMapper submissionMapper;

    public UserQuestionResultVO latestResult(Long examId, Long questionId, String currentTime) {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        if (userId == null || questionId == null) {
            throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        }
        UserSubmit userSubmit = submissionMapper.selectCurrentUserSubmit(userId, examId, questionId, currentTime);
        UserQuestionResultVO resultVO = new UserQuestionResultVO();
        if (userSubmit == null) {
            // 还没有落库结果：告诉前端判题中，而不是解引用 null
            resultVO.setPass(SubmissionPassStatus.JUDGING.getValue());
        } else {
            resultVO.setPass(userSubmit.getPass());
            resultVO.setScore(userSubmit.getScore());
            resultVO.setExeMessage(userSubmit.getExeMessage());
            if (StrUtil.isNotEmpty(userSubmit.getCaseJudgeRes())) {
                resultVO.setUserExeResultList(JSON.parseArray(userSubmit.getCaseJudgeRes(), UserExeResult.class));
            }
        }
        return resultVO;
    }

    public List<SubmissionHistoryVO> submissionHistory(SubmissionHistoryQuery query) {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        if (userId == null) throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        if (query == null) query = new SubmissionHistoryQuery();
        LocalDateTime fromTime = query.getFromTime();
        LocalDateTime toTime = query.getToTime();
        if (fromTime != null && toTime != null && fromTime.isAfter(toTime)) {
            throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        }
        query.setStatus(query.safeStatus());
        PageHelper.startPage(query.safePageNum(), query.safePageSize());
        return submissionMapper.selectSubmissionHistory(userId, query);
    }

    public SubmissionDetailVO submissionDetail(Long submitId) {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        if (userId == null || submitId == null || submitId < 1) {
            throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        }
        SubmissionDetailVO submission = submissionMapper.selectSubmissionDetail(userId, submitId);
        if (submission == null) throw new ServiceException(ResultCode.FAILED_NOT_EXISTS);
        return submission;
    }
}
