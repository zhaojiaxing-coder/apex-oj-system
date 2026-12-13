package com.apexcode.friend.domain.learning;

import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class LearningProgressDTO {
    private Long collectionId;
    private Long questionId;
    private Integer status;
}
