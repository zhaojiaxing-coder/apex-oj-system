package com.apexcode.judge.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.alibaba.fastjson2.JSON;
import com.apexcode.api.domain.UserExeResult;
import com.apexcode.api.domain.dto.JudgeSubmitDTO;
import com.apexcode.api.domain.vo.UserQuestionResultVO;
import com.apexcode.common.core.constants.Constants;
import com.apexcode.common.core.enums.CodeRunStatus;
import com.apexcode.common.core.constants.JudgeConstants;
import com.apexcode.judge.domain.SandBoxExecuteResult;
import com.apexcode.judge.domain.UserSubmit;
import com.apexcode.judge.mapper.UserSubmitMapper;
import com.apexcode.judge.service.IJudgeService;
import com.apexcode.judge.service.ISandboxPoolService;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import io.micrometer.core.instrument.MeterRegistry;

import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class JudgeServiceImpl implements IJudgeService {

    @Autowired
    private ISandboxPoolService sandboxPoolService;

    @Autowired
    private UserSubmitMapper userSubmitMapper;

    @Autowired
    private MeterRegistry meterRegistry;

    @Override
    public UserQuestionResultVO doJudgeJavaCode(JudgeSubmitDTO judgeSubmitDTO) {
        UserQuestionResultVO userQuestionResultVO = new UserQuestionResultVO();
        try {
            judgeSubmitDTO.validate();
        } catch (IllegalArgumentException e) {
            userQuestionResultVO.setPass(Constants.FALSE);
            userQuestionResultVO.setScore(JudgeConstants.ERROR_SCORE);
            userQuestionResultVO.setExeMessage(e.getMessage());
            return userQuestionResultVO;
        }
        userQuestionResultVO.setSubmitId(judgeSubmitDTO.getSubmitId());
        userQuestionResultVO.setSubmissionStatus("JUDGING");
        // 兼容升级前队列中的消息。新请求在入口已分配 ID。
        if (judgeSubmitDTO.getSubmitId() == null) {
            judgeSubmitDTO.setSubmitId(IdWorker.getId());
        }
        try {
            SandBoxExecuteResult sandBoxExecuteResult =
                    sandboxPoolService.exeJavaCode(judgeSubmitDTO.getUserId(), judgeSubmitDTO.getUserCode(), judgeSubmitDTO.getInputList());
            if (sandBoxExecuteResult != null && CodeRunStatus.SUCCEED.equals(sandBoxExecuteResult.getRunStatus())) {
                //比对直接结果  时间限制  空间限制的比对
                userQuestionResultVO = doJudge(judgeSubmitDTO, sandBoxExecuteResult, userQuestionResultVO);
            } else {
                userQuestionResultVO.setSubmissionStatus(statusFor(sandBoxExecuteResult == null
                        ? CodeRunStatus.UNKNOWN_FAILED : sandBoxExecuteResult.getRunStatus()));
                userQuestionResultVO.setPass(Constants.FALSE);
                if (sandBoxExecuteResult != null && sandBoxExecuteResult.getExeMessage() != null) {
                    userQuestionResultVO.setExeMessage(sandBoxExecuteResult.getExeMessage());
                } else {
                    userQuestionResultVO.setExeMessage(CodeRunStatus.UNKNOWN_FAILED.getMsg());
                }
                userQuestionResultVO.setScore(JudgeConstants.ERROR_SCORE);
            }
        } catch (Exception e) {
            // 沙箱不可用、取容器超时等异常必须兜底落一条失败记录：
            // 否则用户提交永远停在「判题中」，MQ 消费端还会因为抛异常无限重投同一条消息
            log.error("判题执行异常, userId: {}, questionId: {}",
                    judgeSubmitDTO.getUserId(), judgeSubmitDTO.getQuestionId(), e);
            userQuestionResultVO.setPass(Constants.FALSE);
            userQuestionResultVO.setSubmissionStatus("SYSTEM_ERROR");
            userQuestionResultVO.setScore(JudgeConstants.ERROR_SCORE);
            userQuestionResultVO.setExeMessage(CodeRunStatus.UNKNOWN_FAILED.getMsg());
            userQuestionResultVO.setUserExeResultList(new ArrayList<>());
        }
        String message = userQuestionResultVO.getExeMessage();
        if (message.codePointCount(0, message.length()) > 500) {
            userQuestionResultVO.setExeMessage(message.substring(0, message.offsetByCodePoints(0, 500)));
        }
        saveUserSubmit(judgeSubmitDTO, userQuestionResultVO);
        log.info("判题完成 submitId={}, pass={}", judgeSubmitDTO.getSubmitId(), userQuestionResultVO.getPass());
        return userQuestionResultVO;
    }

    private String statusFor(CodeRunStatus status) {
        if (status == null) return "SYSTEM_ERROR";
        return switch (status) {
            case COMPILE_FAILED -> "COMPILE_ERROR";
            case OUT_OF_TIME -> "TIME_LIMIT_EXCEEDED";
            case OUT_OF_MEMORY -> "MEMORY_LIMIT_EXCEEDED";
            case NOT_ALL_PASSED -> "WRONG_ANSWER";
            case SUCCEED -> "ACCEPTED";
            default -> "SYSTEM_ERROR";
        };
    }

    private UserQuestionResultVO doJudge(JudgeSubmitDTO judgeSubmitDTO,
                                         SandBoxExecuteResult sandBoxExecuteResult,
                                         UserQuestionResultVO userQuestionResultVO) {
        List<String> exeOutputList = sandBoxExecuteResult.getOutputList();
        List<String> outputList = judgeSubmitDTO.getOutputList();
        if (outputList.size() != exeOutputList.size()) {
            userQuestionResultVO.setSubmissionStatus("WRONG_ANSWER");
            userQuestionResultVO.setScore(JudgeConstants.ERROR_SCORE);
            userQuestionResultVO.setPass(Constants.FALSE);
            userQuestionResultVO.setExeMessage(CodeRunStatus.NOT_ALL_PASSED.getMsg());
            return userQuestionResultVO;
        }
        List<UserExeResult> userExeResultList = new ArrayList<>();
        boolean passed = resultCompare(judgeSubmitDTO, exeOutputList, outputList, userExeResultList);
        return assembleUserQuestionResultVO(judgeSubmitDTO, sandBoxExecuteResult, userQuestionResultVO, userExeResultList, passed);
    }

    private UserQuestionResultVO assembleUserQuestionResultVO(JudgeSubmitDTO judgeSubmitDTO,
                                                              SandBoxExecuteResult sandBoxExecuteResult,
                                                              UserQuestionResultVO userQuestionResultVO,
                                                              List<UserExeResult> userExeResultList, boolean passed) {
        userQuestionResultVO.setUserExeResultList(userExeResultList);
        if (!passed) {
            userQuestionResultVO.setSubmissionStatus("WRONG_ANSWER");
            userQuestionResultVO.setPass(Constants.FALSE);
            userQuestionResultVO.setScore(JudgeConstants.ERROR_SCORE);
            userQuestionResultVO.setExeMessage(CodeRunStatus.NOT_ALL_PASSED.getMsg());
            return userQuestionResultVO;
        }
        // spaceLimit 的单位是 KB，Docker stats 返回的是字节，比较前统一换算
        long spaceLimitBytes = judgeSubmitDTO.getSpaceLimit() * JudgeConstants.BYTES_PER_KB;
        if (sandBoxExecuteResult.getUseMemory() > spaceLimitBytes) {
            userQuestionResultVO.setSubmissionStatus("MEMORY_LIMIT_EXCEEDED");
            userQuestionResultVO.setPass(Constants.FALSE);
            userQuestionResultVO.setScore(JudgeConstants.ERROR_SCORE);
            userQuestionResultVO.setExeMessage(CodeRunStatus.OUT_OF_MEMORY.getMsg());
            return userQuestionResultVO;
        }
        if (sandBoxExecuteResult.getUseTime() > judgeSubmitDTO.getTimeLimit()) {
            userQuestionResultVO.setSubmissionStatus("TIME_LIMIT_EXCEEDED");
            userQuestionResultVO.setPass(Constants.FALSE);
            userQuestionResultVO.setScore(JudgeConstants.ERROR_SCORE);
            userQuestionResultVO.setExeMessage(CodeRunStatus.OUT_OF_TIME.getMsg());
            return userQuestionResultVO;
        }
        userQuestionResultVO.setPass(Constants.TRUE);
        userQuestionResultVO.setSubmissionStatus("ACCEPTED");
        userQuestionResultVO.setExeMessage(CodeRunStatus.SUCCEED.getMsg());
        int score = judgeSubmitDTO.getDifficulty() * JudgeConstants.DEFAULT_SCORE;
        userQuestionResultVO.setScore(score);
        return userQuestionResultVO;
    }

    private boolean resultCompare(JudgeSubmitDTO judgeSubmitDTO, List<String> exeOutputList,
                                  List<String> outputList, List<UserExeResult> userExeResultList) {
        boolean passed = true;
        for (int index = 0; index < outputList.size(); index++) {
            String output = outputList.get(index);
            String exeOutPut = exeOutputList.get(index);
            String input = judgeSubmitDTO.getInputList().get(index);
            UserExeResult userExeResult = new UserExeResult();
            userExeResult.setInput(input);
            userExeResult.setOutput(output);
            userExeResult.setExeOutput(exeOutPut);
            userExeResultList.add(userExeResult);
            if (!output.equals(exeOutPut)) {
                passed = false;
                log.debug("判题用例不匹配 submitId={}, caseIndex={}", judgeSubmitDTO.getSubmitId(), index);
            }
        }
        return passed;
    }

    private void saveUserSubmit(JudgeSubmitDTO judgeSubmitDTO, UserQuestionResultVO userQuestionResultVO) {
        meterRegistry.counter("apex.judge.submissions", "result",
                Integer.valueOf(Constants.TRUE).equals(userQuestionResultVO.getPass()) ? "passed" : "failed").increment();
        UserSubmit userSubmit = new UserSubmit();
        BeanUtil.copyProperties(userQuestionResultVO, userSubmit);
        userSubmit.setUserId(judgeSubmitDTO.getUserId());
        userSubmit.setQuestionId(judgeSubmitDTO.getQuestionId());
        userSubmit.setExamId(judgeSubmitDTO.getExamId());
        userSubmit.setProgramType(judgeSubmitDTO.getProgramType());
        userSubmit.setUserCode(judgeSubmitDTO.getUserCode());
        userSubmit.setCaseJudgeRes(JSON.toJSONString(userQuestionResultVO.getUserExeResultList()));
        userSubmit.setCreateBy(judgeSubmitDTO.getUserId());
        userSubmit.setSubmitId(judgeSubmitDTO.getSubmitId());
        userSubmit.setSubmissionStatus(userQuestionResultVO.getSubmissionStatus());
        userSubmit.setPass(userQuestionResultVO.getPass());
        userSubmitMapper.saveLatest(userSubmit);
        userSubmitMapper.updateSubmission(userSubmit);
    }
}
