package com.apexcode.friend.question.model;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class QuestionVO {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long questionId;

    private String title;

    private Integer difficulty;

    @Getter
    @Setter
    public static class QuestionDetailVO extends QuestionVO {
        private Long timeLimit;
        private Long spaceLimit;
        private String content;
        private String defaultCode;
    }
}
