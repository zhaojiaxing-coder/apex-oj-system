package com.apexcode.friend.domain.user.dto;

import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;

/** 收件箱筛选条件。所有结果均限定为当前登录用户。 */
@Getter
@Setter
public class UserMessageQueryDTO {
    private Integer pageNum = 1;
    private Integer pageSize = 10;
    private Boolean read;
    private Boolean deleted;
    private String keyword;
    private LocalDate from;
    private LocalDate to;

    public int safePageNum() { return pageNum == null || pageNum < 1 ? 1 : pageNum; }
    public int safePageSize() { return pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, 100); }
    public String safeKeyword() {
        if (keyword == null || keyword.isBlank()) return null;
        return keyword.trim().substring(0, Math.min(keyword.trim().length(), 100));
    }
}
