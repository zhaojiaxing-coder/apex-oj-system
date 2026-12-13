package com.apexcode.friend.domain.user.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class SubmissionHistoryQueryDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 20;
    private Long questionId;
    private Long examId;
    private String status;
    private LocalDateTime fromTime;
    private LocalDateTime toTime;

    public int safePageNum() { return pageNum == null || pageNum < 1 ? 1 : pageNum; }
    public int safePageSize() { return pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100); }
    public String safeStatus() {
        if (status == null || status.isBlank()) return null;
        String value = status.trim().toUpperCase(java.util.Locale.ROOT);
        return java.util.Set.of("JUDGING", "ACCEPTED", "WRONG_ANSWER", "COMPILE_ERROR",
                "TIME_LIMIT_EXCEEDED", "MEMORY_LIMIT_EXCEEDED", "SYSTEM_ERROR").contains(value) ? value : "INVALID";
    }
}
