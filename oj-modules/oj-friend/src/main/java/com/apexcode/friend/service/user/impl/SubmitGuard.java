package com.apexcode.friend.service.user.impl;

import com.apexcode.api.domain.dto.JudgeSubmitDTO;
import com.apexcode.common.core.constants.CacheConstants;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.redis.service.RedisService;
import com.apexcode.common.security.exception.ServiceException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/** 提交入口的防刷边界：冷却、重复代码与每日限额。 */
@Component
public class SubmitGuard {

    @Autowired
    private RedisService redisService;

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
        switch ((int) result) {
            case 1 -> { return; }
            case -1 -> throw new ServiceException(ResultCode.FAILED_FREQUENT);
            case -2 -> throw new ServiceException(ResultCode.FAILED_DUPLICATE_SUBMIT);
            case -3 -> throw new ServiceException(ResultCode.FAILED_TIME_LIMIT);
            default -> throw new IllegalStateException("提交限制服务返回未知结果");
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
