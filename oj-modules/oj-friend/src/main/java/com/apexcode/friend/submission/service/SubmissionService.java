package com.apexcode.friend.submission.service;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONException;
import cn.hutool.json.JSONUtil;
import com.apexcode.api.RemoteJudgeService;
import com.apexcode.api.domain.dto.JudgeSubmitDTO;
import com.apexcode.api.domain.vo.UserQuestionResultVO;
import com.apexcode.common.core.constants.Constants;
import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.enums.ProgramType;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.core.utils.ThreadLocalUtil;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.friend.question.mapper.QuestionMapper;
import com.apexcode.friend.question.model.Question;
import com.apexcode.friend.question.model.Question.TestCase;
import com.apexcode.friend.submission.dispatch.JudgeTaskPublisher;
import com.apexcode.friend.submission.mapper.SubmissionMapper;
import com.apexcode.friend.submission.model.SubmissionRequests.SubmitCodeRequest;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SubmissionService {
    private final QuestionMapper questionMapper;
    private final RemoteJudgeService remoteJudgeService;
    private final JudgeTaskPublisher taskPublisher;
    private final SubmissionMapper submissionMapper;
    private final SubmissionRateLimiter rateLimiter;

    public R<UserQuestionResultVO> submit(SubmitCodeRequest submission) {
        JudgeSubmitDTO request = prepare(submission);
        try {
            R<UserQuestionResultVO> result = remoteJudgeService.doJudgeJavaCode(request);
            if (result == null || result.getData() == null) {
                submissionMapper.failSubmission(request.getSubmitId(), "同步判题服务未返回结果");
            } else {
                result.getData().setSubmitId(request.getSubmitId());
            }
            return result;
        } catch (RuntimeException e) {
            submissionMapper.failSubmission(request.getSubmitId(), "同步判题服务调用失败");
            throw e;
        }
    }

    public Long submitAsync(SubmitCodeRequest submission) {
        JudgeSubmitDTO request = prepare(submission);
        try {
            taskPublisher.publish(request);
            return request.getSubmitId();
        } catch (RuntimeException e) {
            submissionMapper.failSubmission(request.getSubmitId(), "异步判题任务投递失败");
            throw e;
        }
    }

    private JudgeSubmitDTO prepare(SubmitCodeRequest submission) {
        if (!ProgramType.JAVA.getValue().equals(submission.getProgramType())) {
            throw new ServiceException(ResultCode.FAILED_NOT_SUPPORT_PROGRAM);
        }
        JudgeSubmitDTO request = buildJudgeRequest(submission);
        rateLimiter.check(request);
        submissionMapper.insertSubmission(request);
        return request;
    }

    private JudgeSubmitDTO buildJudgeRequest(SubmitCodeRequest submission) {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        Long questionId = submission.getQuestionId();
        Long examId = submission.getExamId();
        if (userId == null || questionId == null || StrUtil.isBlank(submission.getUserCode())) {
            throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        }
        if (examId != null && !submissionMapper.canSubmit(userId, examId, questionId)) {
            throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        }

        // 编辑题目后搜索索引可能滞后，判题统一读取当前题目。
        Question question = questionMapper.selectById(questionId);
        if (question == null) {
            throw new ServiceException(ResultCode.FAILED_NOT_EXISTS);
        }
        JudgeSubmitDTO request = BeanUtil.copyProperties(question, JudgeSubmitDTO.class);
        request.setSubmitId(IdWorker.getId());
        request.setUserId(userId);
        request.setExamId(examId);
        request.setProgramType(submission.getProgramType());
        if (StrUtil.isBlank(question.getMainFuc()) || StrUtil.isBlank(question.getQuestionCase())) {
            throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        }
        request.setUserCode(insertMainMethod(submission.getUserCode(), question.getMainFuc()));
        try {
            List<TestCase> cases = JSONUtil.toList(question.getQuestionCase(), TestCase.class);
            if (cases == null || cases.stream().anyMatch(java.util.Objects::isNull)) {
                throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
            }
            request.setInputList(cases.stream().map(TestCase::getInput).toList());
            request.setOutputList(cases.stream().map(TestCase::getOutput).toList());
            request.validate();
        } catch (JSONException | IllegalArgumentException e) {
            throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        }
        return request;
    }

    private String insertMainMethod(String userCode, String mainFunc) {
        int closingBrace = userCode.lastIndexOf('}');
        if (closingBrace != -1) {
            return userCode.substring(0, closingBrace) + "\n" + mainFunc + "\n" + userCode.substring(closingBrace);
        }
        throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
    }
}
