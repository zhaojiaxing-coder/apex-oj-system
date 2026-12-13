package com.apexcode.friend.question.model;

import com.apexcode.common.core.domain.PageQueryDTO;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class QuestionSearchQuery extends PageQueryDTO {

    private String keyword;

    private Integer difficulty;
}
