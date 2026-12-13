package com.apexcode.judge;

import com.apexcode.api.domain.dto.JudgeSubmissionPolicy;
import com.apexcode.common.core.enums.CodeRunStatus;
import com.apexcode.judge.sandbox.callback.DockerStartResultCallback;
import com.apexcode.judge.sandbox.config.DockerHostPolicy;
import com.apexcode.judge.sandbox.model.CommandLineArguments;
import com.github.dockerjava.api.model.Frame;
import com.github.dockerjava.api.model.StreamType;
import org.junit.jupiter.api.Test;
import org.springframework.core.type.classreading.SimpleMetadataReaderFactory;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 只覆盖判题边界的纯逻辑，不启动 Spring、Docker 或外部中间件。 */
class JudgeGuardrailsTest {

    @Test
    void springCanScanJava21ApplicationClasses() throws Exception {
        String application = ApexOJJudgeApplication.class.getName();
        var metadata = new SimpleMetadataReaderFactory().getMetadataReader(application);
        assertEquals(application, metadata.getClassMetadata().getClassName());
    }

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

    @Test
    void preservesEmptyArgumentsAndSplitUtf8Frames() {
        assertArrayEquals(new String[]{"", "a b", ""}, CommandLineArguments.parse("''   a\\ b \"\""));
        assertThrows(IllegalArgumentException.class, () -> CommandLineArguments.parse("'unfinished"));
        byte[] text = "中文".getBytes(StandardCharsets.UTF_8);
        DockerStartResultCallback callback = new DockerStartResultCallback();
        callback.onNext(new Frame(StreamType.STDOUT, Arrays.copyOfRange(text, 0, 1)));
        callback.onNext(new Frame(StreamType.STDERR, new byte[]{65}));
        callback.onNext(new Frame(StreamType.STDOUT, Arrays.copyOfRange(text, 1, text.length)));
        assertEquals("中文", callback.getMessage());
        assertEquals("A", callback.getErrorMessage());
        assertFalse(callback.isOutputLimitExceeded());
    }

    @Test
    void enforcesCombinedByteBudgetEvenAfterAnOversizedFrame() {
        DockerStartResultCallback callback = new DockerStartResultCallback();
        callback.setMaxOutputBytes(4);
        callback.onNext(new Frame(StreamType.STDOUT, new byte[]{65, 66}));
        callback.onNext(new Frame(StreamType.STDERR, new byte[]{67, 68, 69}));
        callback.onNext(new Frame(StreamType.STDOUT, new byte[]{70}));
        assertTrue(callback.isOutputLimitExceeded());
        assertEquals("AB", callback.getMessage());
    }
}
