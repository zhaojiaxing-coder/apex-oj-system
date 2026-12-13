package com.apexcode.friend.domain.user.dto;

import lombok.Getter;
import lombok.Setter;
import java.util.List;

@Getter
@Setter
public class MessageBatchActionDTO {
    private List<Long> messageIds;

    public boolean isValid() {
        return messageIds != null && !messageIds.isEmpty() && messageIds.size() <= 100
                && messageIds.stream().allMatch(id -> id != null && id > 0)
                && messageIds.stream().distinct().count() == messageIds.size();
    }
}
