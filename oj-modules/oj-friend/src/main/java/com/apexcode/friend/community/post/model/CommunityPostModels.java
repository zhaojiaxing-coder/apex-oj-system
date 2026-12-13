package com.apexcode.friend.community.post.model;

import com.apexcode.common.core.community.CommunityVocabulary.Category;
import com.apexcode.common.core.community.CommunityVocabulary.PostListScope;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** 帖子查询、写入和展示 DTO。数据库映射只落在显式的只读视图上。 */
public final class CommunityPostModels {
    private CommunityPostModels() { }

    @Getter
    @Setter
    public static class Query {
        private int pageNum = 1;
        private int pageSize = 20;
        private String keyword;
        private String category;
        private String tag;
        @JsonSerialize(using = ToStringSerializer.class)
        private Long examId;
        private String scope = PostListScope.PUBLIC.name();
    }

    @Getter
    @Setter
    public static class WriteRequest {
        private String type;
        private String category;
        @JsonSerialize(using = ToStringSerializer.class)
        private Long examId;
        private String title;
        private String content;
        private List<String> tags = new ArrayList<>();
    }

    @Getter
    @Setter
    public static class EditRequest {
        private String category;
        private String title;
        private String content;
        private List<String> tags = new ArrayList<>();
    }

    @Getter
    @Setter
    public static class Summary {
        @JsonSerialize(using = ToStringSerializer.class)
        private Long postId;
        @JsonSerialize(using = ToStringSerializer.class)
        private Long authorId;
        private String authorName;
        private String authorAvatar;
        private String type;
        private String category;
        @JsonSerialize(using = ToStringSerializer.class)
        private Long examId;
        private String examTitle;
        private String title;
        private String contentPreview;
        private boolean locked;
        private boolean pinned;
        private boolean featured;
        private long likeCount;
        private long favoriteCount;
        private long commentCount;
        private boolean liked;
        private boolean favorited;
        private boolean subscribed;
        private List<String> tags = new ArrayList<>();
        private LocalDateTime createTime;
        private LocalDateTime lastActivityTime;
    }

    @Getter
    @Setter
    public static class Detail extends Summary {
        private String content;
        private String status;
        private LocalDateTime updateTime;
    }

    public record Filter(PostListScope scope, Category category, Long examId, String keyword, String tagKey) {
        public boolean isMine() { return scope == PostListScope.MINE; }
        public boolean isFavorites() { return scope == PostListScope.FAVORITES; }
        public boolean isSubscribed() { return scope == PostListScope.SUBSCRIBED; }
    }

    public record CategoryOption(String value, String label) {}
}
