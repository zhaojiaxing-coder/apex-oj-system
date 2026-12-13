package com.apexcode.friend.domain.learning;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
public class CollectionView {
    private String collectionId;
    private String title;
    private String description;
    private int publishStatus;
    private int sortOrder;
    private LocalDateTime joinTime;
    private int questionCount;
    private int completedCount;
    private int inProgressCount;
    private List<Item> items;

    public boolean isJoined() {
        return joinTime != null;
    }

    public int getNotStartedCount() {
        return questionCount - completedCount - inProgressCount;
    }

    public int getProgressPercent() {
        return questionCount == 0 ? 0 : completedCount * 100 / questionCount;
    }

    public String getNextQuestionId() {
        if (!isJoined() || publishStatus != 1 || items == null) return null;
        return items.stream().filter(item -> item.status != 2).map(Item::getQuestionId).findFirst().orElse(null);
    }

    @Getter
    @Setter
    public static class Item {
        private String questionId;
        private String title;
        private int difficulty;
        private int sortOrder;
        private int status;
        private LocalDateTime completedTime;
    }
}
