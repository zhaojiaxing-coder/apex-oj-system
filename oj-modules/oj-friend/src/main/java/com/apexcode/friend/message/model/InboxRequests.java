package com.apexcode.friend.message.model;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.util.List;

public final class InboxRequests {
    private InboxRequests() {}

    /** 收件箱筛选条件。所有结果均限定为当前登录用户。 */
    @Getter
    @Setter
    public static class UserMessageQueryDTO {
        private static final int DEFAULT_PAGE_SIZE = 10;
        private static final int MAX_PAGE_SIZE = 100;
        private static final int MAX_KEYWORD_LENGTH = 100;

        private Integer pageNum = 1;
        private Integer pageSize = DEFAULT_PAGE_SIZE;
        private Boolean read;
        private Boolean deleted;
        private String keyword;
        private LocalDate from;
        private LocalDate to;

        public int safePageNum() { return pageNum == null || pageNum < 1 ? 1 : pageNum; }
        public int safePageSize() {
            return pageSize == null || pageSize < 1 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        }

        public String safeKeyword() {
            if (keyword == null || keyword.isBlank()) return null;
            String trimmed = keyword.trim();
            return trimmed.substring(0, Math.min(trimmed.length(), MAX_KEYWORD_LENGTH));
        }
    }

    @Getter
    @Setter
    public static class BatchMessageRequest {
        private static final int MAX_BATCH_SIZE = 100;

        private List<Long> messageIds;

        public boolean isValid() {
            return messageIds != null && !messageIds.isEmpty() && messageIds.size() <= MAX_BATCH_SIZE
                    && messageIds.stream().allMatch(id -> id != null && id > 0)
                    && messageIds.stream().distinct().count() == messageIds.size();
        }
    }
}
