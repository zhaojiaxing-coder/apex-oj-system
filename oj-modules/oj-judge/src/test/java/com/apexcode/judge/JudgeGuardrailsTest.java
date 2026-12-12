package com.apexcode.judge;

import com.apexcode.common.core.enums.CodeRunStatus;
import com.apexcode.judge.callback.DockerStartResultCallback;
import com.apexcode.judge.config.DockerHostPolicy;
import com.apexcode.judge.domain.CommandLineArguments;
import com.apexcode.judge.domain.JudgeSubmissionPolicy;
import com.github.dockerjava.api.model.Frame;
import com.github.dockerjava.api.model.StreamType;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 只覆盖判题边界的纯逻辑，不启动 Spring、Docker 或外部中间件。 */
class JudgeGuardrailsTest {

    @Test
    void protectsCommandOutputAndDockerBoundary() {
        assertArrayEquals(new String[]{"10", "two words"},
                CommandLineArguments.parse("10 \"two words\""));

        DockerStartResultCallback callback = new DockerStartResultCallback();
        callback.setMaxOutputBytes(4);
        callback.onNext(new Frame(StreamType.STDOUT, "12345".getBytes(StandardCharsets.UTF_8)));
        assertTrue(callback.isOutputLimitExceeded());
        assertEquals(CodeRunStatus.OUTPUT_LIMIT, callback.getCodeRunStatus());

        assertDoesNotThrow(() -> DockerHostPolicy.validate("unix:///var/run/docker.sock"));
        assertThrows(IllegalArgumentException.class,
                () -> DockerHostPolicy.validate("tcp://10.0.0.8:2375"));
    }

    @Test
    void protectsSubmissionSizeAndCaseShape() {
        assertDoesNotThrow(() -> JudgeSubmissionPolicy.validate(
                "class Solution {}", List.of("1 2"), List.of("3"), 1_000L, 64_000L));
        assertThrows(IllegalArgumentException.class, () -> JudgeSubmissionPolicy.validate(
                "class Solution {}", List.of("1"), List.of(), 1_000L, 64_000L));
        assertThrows(IllegalArgumentException.class, () -> JudgeSubmissionPolicy.validate(
                "class Solution {}", List.of("1"), List.of("1"), 60_001L, 64_000L));
    }
}
