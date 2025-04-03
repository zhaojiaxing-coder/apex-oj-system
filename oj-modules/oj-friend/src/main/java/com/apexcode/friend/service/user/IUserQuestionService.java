package com.apexcode.friend.service.user;

import com.apexcode.api.domain.vo.UserQuestionResultVO;
import com.apexcode.common.core.domain.R;
import com.apexcode.friend.domain.user.dto.UserSubmitDTO;

/**
 * @ClassName IUserQuestionService
 * @Description
 * @Author ZJX
 * @Date 2025/3/28 12:46
 * @Version 1.0
 **/
public interface IUserQuestionService {
    R<UserQuestionResultVO> submit(UserSubmitDTO submitDTO);

    boolean rabbitSubmit(UserSubmitDTO submitDTO);

    UserQuestionResultVO exeResult(Long examId, Long questionId, String currentTime);
}
