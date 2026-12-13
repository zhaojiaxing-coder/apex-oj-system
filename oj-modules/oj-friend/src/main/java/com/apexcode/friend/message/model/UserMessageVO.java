package com.apexcode.friend.message.model;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class UserMessageVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long messageId;
    private String messageTitle;
    private String messageContent;
    private LocalDateTime createTime;
    private boolean read;
}
