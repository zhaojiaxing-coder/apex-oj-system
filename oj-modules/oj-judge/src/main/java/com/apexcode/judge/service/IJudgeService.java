package com.apexcode.judge.service;

import com.apexcode.api.domain.dto.JudgeSubmitDTO;
import com.apexcode.api.domain.vo.UserQuestionResultVO;

/**
 * @ClassName IJudgeService
 * @Description
 * @Author ZJX
 * @Date 2025/3/31 16:11
 * @Version 1.0
 **/
public interface IJudgeService {
    UserQuestionResultVO doJudgeJavaCode(JudgeSubmitDTO judgeSubmitDTO);
}
