package com.apexcode.friend.service.question;

import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.friend.domain.question.dto.QuestionQueryDTO;
import com.apexcode.friend.domain.user.vo.QuestionDetailVO;

/**
 * @ClassName IQuestionService
 * @Description
 * @Author ZJX
 * @Date 2025/3/24 13:18
 * @Version 1.0
 **/
public interface IQuestionService {
    TableDataInfo list(QuestionQueryDTO questionQueryDTO);

    QuestionDetailVO detail(Long questionId);


    String preQuestion(Long questionId);

    String nextQuestion(Long questionId);
}
