package com.apexcode.judge.evaluation;

import com.apexcode.api.domain.dto.JudgeSubmitDTO;
import com.apexcode.common.core.enums.CodeRunStatus;
import com.apexcode.judge.result.mapper.JudgeResultMapper;
import com.apexcode.judge.sandbox.model.SandboxExecutionResult;
import com.apexcode.judge.sandbox.service.JavaSandbox;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JudgeBehaviorTest {
    private final JudgeResultMapper mapper = mock(JudgeResultMapper.class);
    private final JavaSandbox sandbox = mock(JavaSandbox.class);
    private final JudgingService judge = new JudgingService(sandbox, mapper, new SimpleMeterRegistry());

    @ParameterizedTest
    @CsvSource({"bad,1025,11,WRONG_ANSWER,0", "ok,1025,11,MEMORY_LIMIT_EXCEEDED,0",
            "ok,1024,11,TIME_LIMIT_EXCEEDED,0", "ok,1024,10,ACCEPTED,200"})
    void outputThenMemoryThenTime(String output, long memory, long time, String status, int score) {
        var request = validRequest();
        when(sandbox.execute(any(), any(), any())).thenReturn(
                SandboxExecutionResult.success(CodeRunStatus.SUCCEED, List.of(output), memory, time));
        var result = judge.doJudgeJavaCode(request);
        assertEquals(status, result.getSubmissionStatus());
        assertEquals(score, result.getScore());
        assertEquals(99L, result.getSubmitId());
        var writes = inOrder(mapper);
        writes.verify(mapper).saveLatest(argThat(row -> row.getScore() == score));
        writes.verify(mapper).updateSubmission(argThat(row -> status.equals(row.getSubmissionStatus())));
    }

    @Test void validationFailureSkipsSandboxAndBothWrites() {
        assertEquals(0, judge.doJudgeJavaCode(new JudgeSubmitDTO()).getPass());
        verifyNoInteractions(mapper, sandbox);
    }

    // 原 JudgeServiceImpl 对执行失败保留诊断，缺失结果和未映射状态均按系统错误处理。
    @ParameterizedTest
    @CsvSource({"COMPILE_FAILED,COMPILE_ERROR", "OUTPUT_LIMIT,SYSTEM_ERROR",
            "NOT_ALL_PASSED,WRONG_ANSWER", "OUT_OF_TIME,TIME_LIMIT_EXCEEDED",
            "OUT_OF_MEMORY,MEMORY_LIMIT_EXCEEDED"})
    void failedExecutionRetainsDiagnostic(CodeRunStatus status, String expected) {
        when(sandbox.execute(any(), any(), any())).thenReturn(SandboxExecutionResult.fail(status, "诊断"));
        var result = judge.doJudgeJavaCode(validRequest());
        assertEquals(expected, result.getSubmissionStatus());
        assertEquals("诊断", result.getExeMessage());
        assertEquals(0, result.getPass());
        assertEquals(0, result.getScore());
    }

    @Test void missingExecutionStillFinalizesHistory() {
        var result = judge.doJudgeJavaCode(validRequest());
        assertEquals("SYSTEM_ERROR", result.getSubmissionStatus());
        verify(mapper).updateSubmission(argThat(row -> "SYSTEM_ERROR".equals(row.getSubmissionStatus())));
    }

    @Test void differentCaseCountProducesNoPartialCaseResults() {
        when(sandbox.execute(any(), any(), any())).thenReturn(
                SandboxExecutionResult.success(CodeRunStatus.SUCCEED, List.of(), 0L, 0L));
        var result = judge.doJudgeJavaCode(validRequest());
        assertEquals("WRONG_ANSWER", result.getSubmissionStatus());
        assertNull(result.getUserExeResultList());
    }

    private JudgeSubmitDTO validRequest() {
        var request = new JudgeSubmitDTO();
        request.setSubmitId(99L);
        request.setUserId(7L);
        request.setQuestionId(2L);
        request.setUserCode("class Solution {}");
        request.setProgramType(0);
        request.setDifficulty(2);
        request.setInputList(List.of("in"));
        request.setOutputList(List.of("ok"));
        request.setSpaceLimit(1L);
        request.setTimeLimit(10L);
        return request;
    }
}
