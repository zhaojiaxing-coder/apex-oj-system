package com.apexcode.friend.domain.user.vo;

import com.apexcode.friend.domain.question.vo.QuestionVO;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class QuestionDetailVO extends QuestionVO {

    private Long timeLimit;

    private Long spaceLimit;

    private String content;

    private String defaultCode;
}
