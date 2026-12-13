package com.apexcode.judge.evaluation;

import cn.hutool.core.bean.BeanUtil;
import com.alibaba.fastjson2.JSON;
import com.apexcode.api.domain.SubmissionStatus;
import com.apexcode.api.domain.dto.JudgeSubmitDTO;
import com.apexcode.api.domain.vo.UserQuestionResultVO;
import com.apexcode.common.core.constants.JudgeConstants;
import com.apexcode.common.core.enums.CodeRunStatus;
import com.apexcode.common.core.enums.SubmissionPassStatus;
import com.apexcode.judge.result.mapper.JudgeResultMapper;
import com.apexcode.judge.result.model.UserSubmit;
import com.apexcode.judge.sandbox.model.SandboxExecutionResult;
import com.apexcode.judge.sandbox.service.JavaSandbox;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;

@Service
@Slf4j
@RequiredArgsConstructor
public class JudgingService {

    private static final int MAX_MESSAGE_CODE_POINTS = 500;

    private final JavaSandbox sandbox;
    private final JudgeResultMapper resultMapper;
    private final MeterRegistry meterRegistry;

    public UserQuestionResultVO doJudgeJavaCode(JudgeSubmitDTO request) {
        UserQuestionResultVO result = new UserQuestionResultVO();
        try {
            request.validate();
        } catch (IllegalArgumentException e) {
            result.setPass(SubmissionPassStatus.FAILED.getValue());
            result.setScore(JudgeConstants.ERROR_SCORE);
            result.setExeMessage(e.getMessage());
            return result;
        }
        result.setSubmitId(request.getSubmitId());
        result.setSubmissionStatus(SubmissionStatus.JUDGING.name());
        // 兼容升级前队列中的消息。新请求在入口已分配 ID。
        if (request.getSubmitId() == null) {
            request.setSubmitId(IdWorker.getId());
        }
        try {
            SandboxExecutionResult run =
                    sandbox.execute(request.getUserId(), request.getUserCode(), request.getInputList());
            VerdictRules.evaluate(request, run, result);
        } catch (Exception e) {
            // 沙箱不可用、取容器超时等异常必须兜底落一条失败记录：
            // 否则用户提交永远停在「判题中」，MQ 消费端还会因为抛异常无限重投同一条消息
            log.error("判题执行异常, userId: {}, questionId: {}",
                    request.getUserId(), request.getQuestionId(), e);
            result.setPass(SubmissionPassStatus.FAILED.getValue());
            result.setSubmissionStatus(SubmissionStatus.SYSTEM_ERROR.name());
            result.setScore(JudgeConstants.ERROR_SCORE);
            result.setExeMessage(CodeRunStatus.UNKNOWN_FAILED.getMsg());
            result.setUserExeResultList(new ArrayList<>());
        }
        truncateMessage(result);
        persistResult(request, result);
        log.info("判题完成 submitId={}, pass={}", request.getSubmitId(), result.getPass());
        return result;
    }

    private void truncateMessage(UserQuestionResultVO result) {
        String message = result.getExeMessage();
        if (message.codePointCount(0, message.length()) > MAX_MESSAGE_CODE_POINTS) {
            result.setExeMessage(message.substring(0, message.offsetByCodePoints(0, MAX_MESSAGE_CODE_POINTS)));
        }
    }

    private void persistResult(JudgeSubmitDTO request, UserQuestionResultVO result) {
        meterRegistry.counter("apex.judge.submissions", "result",
                SubmissionPassStatus.PASSED.getValue().equals(result.getPass()) ? "passed" : "failed").increment();
        UserSubmit userSubmit = new UserSubmit();
        BeanUtil.copyProperties(result, userSubmit);
        userSubmit.setUserId(request.getUserId());
        userSubmit.setQuestionId(request.getQuestionId());
        userSubmit.setExamId(request.getExamId());
        userSubmit.setProgramType(request.getProgramType());
        userSubmit.setUserCode(request.getUserCode());
        userSubmit.setCaseJudgeRes(JSON.toJSONString(result.getUserExeResultList()));
        userSubmit.setCreateBy(request.getUserId());
        userSubmit.setSubmitId(request.getSubmitId());
        userSubmit.setSubmissionStatus(result.getSubmissionStatus());
        userSubmit.setPass(result.getPass());
        resultMapper.saveLatest(userSubmit);
        resultMapper.updateSubmission(userSubmit);
    }
}
