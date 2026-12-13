package com.apexcode.judge.evaluation;

import com.apexcode.api.domain.SubmissionStatus;
import com.apexcode.api.domain.UserExeResult;
import com.apexcode.api.domain.dto.JudgeSubmitDTO;
import com.apexcode.api.domain.vo.UserQuestionResultVO;
import com.apexcode.common.core.constants.JudgeConstants;
import com.apexcode.common.core.enums.CodeRunStatus;
import com.apexcode.common.core.enums.SubmissionPassStatus;
import com.apexcode.judge.sandbox.model.SandboxExecutionResult;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

/** 先处理执行状态，再按输出、内存、时间判定。输出数量不匹配时不生成部分用例。 */
@Slf4j
final class VerdictRules {
    private VerdictRules() {}

    static void evaluate(JudgeSubmitDTO request, SandboxExecutionResult run, UserQuestionResultVO result) {
        if (run == null || run.getRunStatus() != CodeRunStatus.SUCCEED) {
            CodeRunStatus status = run == null ? CodeRunStatus.UNKNOWN_FAILED : run.getRunStatus();
            String message = run == null ? null : run.getExeMessage();
            reject(result, status, message == null ? CodeRunStatus.UNKNOWN_FAILED.getMsg() : message);
            return;
        }
        List<String> actual = run.getOutputList();
        List<String> expected = request.getOutputList();
        if (actual.size() != expected.size()) {
            reject(result, CodeRunStatus.NOT_ALL_PASSED);
            return;
        }
        List<UserExeResult> cases = new ArrayList<>();
        boolean passed = compareCases(request, actual, expected, cases);
        result.setUserExeResultList(cases);
        if (!passed) {
            reject(result, CodeRunStatus.NOT_ALL_PASSED);
        } else if (run.getUseMemory() > request.getSpaceLimit() * JudgeConstants.BYTES_PER_KB) {
            reject(result, CodeRunStatus.OUT_OF_MEMORY);
        } else if (run.getUseTime() > request.getTimeLimit()) {
            reject(result, CodeRunStatus.OUT_OF_TIME);
        } else {
            result.setPass(SubmissionPassStatus.PASSED.getValue());
            result.setSubmissionStatus(SubmissionStatus.ACCEPTED.name());
            result.setExeMessage(CodeRunStatus.SUCCEED.getMsg());
            result.setScore(request.getDifficulty() * JudgeConstants.DEFAULT_SCORE);
        }
    }

    private static void reject(UserQuestionResultVO result, CodeRunStatus status) {
        reject(result, status, status.getMsg());
    }

    private static void reject(UserQuestionResultVO result, CodeRunStatus status, String message) {
        result.setSubmissionStatus(SubmissionStatus.fromExecution(status).name());
        result.setPass(SubmissionPassStatus.FAILED.getValue());
        result.setScore(JudgeConstants.ERROR_SCORE);
        result.setExeMessage(message);
    }

    private static boolean compareCases(JudgeSubmitDTO request, List<String> actualOutputs,
                                        List<String> outputList, List<UserExeResult> cases) {
        boolean passed = true;
        for (int index = 0; index < outputList.size(); index++) {
            String output = outputList.get(index);
            String actualOutput = actualOutputs.get(index);
            String input = request.getInputList().get(index);
            UserExeResult testCase = new UserExeResult();
            testCase.setInput(input);
            testCase.setOutput(output);
            testCase.setExeOutput(actualOutput);
            cases.add(testCase);
            if (!output.equals(actualOutput)) {
                passed = false;
                log.debug("判题用例不匹配 submitId={}, caseIndex={}", request.getSubmitId(), index);
            }
        }
        return passed;
    }
}
