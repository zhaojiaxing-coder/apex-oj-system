package com.apexcode.friend.submission.service;

import com.apexcode.api.domain.dto.JudgeSubmitDTO;
import com.apexcode.common.core.constants.CacheConstants;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.redis.service.RedisService;
import com.apexcode.common.security.exception.ServiceException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 提交入口的防刷边界：冷却、重复代码与每日限额。 */
@Component
@RequiredArgsConstructor
public class SubmissionRateLimiter {

    private final RedisService redisService;

    @Value("${submit.limit.cooldown-seconds:5}")
    private long cooldownSeconds;

    @Value("${submit.limit.daily-per-user:200}")
    private long dailyLimit;

    @Value("${submit.limit.duplicate-window-seconds:60}")
    private long duplicateWindowSeconds;

    public void check(JudgeSubmitDTO submit) {
        String scope = submit.getExamId() == null ? "practice" : submit.getExamId().toString();
        String subject = submit.getUserId() + ":" + scope + ":" + submit.getQuestionId();

        String cooldownKey = CacheConstants.SUBMIT_COOLDOWN + subject;
        String codeKey = CacheConstants.SUBMIT_CODE_HASH + subject + ":" + fingerprint(submit.getUserCode());
        String dailyKey = CacheConstants.SUBMIT_DAILY_COUNT + submit.getUserId() + ":" + LocalDate.now();
        long result = redisService.acquireSubmitPermit(cooldownKey, codeKey, dailyKey,
                Math.max(1, cooldownSeconds), Math.max(1, duplicateWindowSeconds),
                Math.max(1, dailyLimit), secondsToMidnight());
        Permit.check((int) result);
    }

    /** 与 Redis 提交守卫脚本的返回码一一对应。 */
    private enum Permit {
        ALLOWED(1, null),
        COOLDOWN(-1, ResultCode.FAILED_FREQUENT),
        DUPLICATE(-2, ResultCode.FAILED_DUPLICATE_SUBMIT),
        DAILY_LIMIT(-3, ResultCode.FAILED_TIME_LIMIT);

        private final int code;
        private final ResultCode error;

        Permit(int code, ResultCode error) {
            this.code = code;
            this.error = error;
        }

        static void check(int code) {
            for (Permit permit : values()) {
                if (permit.code != code) continue;
                if (permit.error != null) throw new ServiceException(permit.error);
                return;
            }
            throw new IllegalStateException("提交限制服务返回未知结果");
        }
    }

    private long secondsToMidnight() {
        return Math.max(1, Duration.between(LocalDateTime.now(),
                LocalDate.now().plusDays(1).atStartOfDay()).getSeconds());
    }

    private String fingerprint(String code) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest((code == null ? "" : code).getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(16);
            for (int i = 0; i < 8; i++) {
                result.append(String.format("%02x", digest[i] & 0xff));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("JRE 缺少 SHA-256", e);
        }
    }
}
