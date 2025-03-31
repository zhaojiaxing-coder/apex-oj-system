package com.apexcode.judge.service.impl;

import com.apexcode.api.domain.dto.JudgeSubmitDTO;
import com.apexcode.api.domain.vo.UserQuestionResultVO;
import com.apexcode.common.core.constants.Constants;
import com.apexcode.common.core.enums.CodeRunStatus;
import com.apexcode.judge.domain.SandBoxExecuteResult;
import com.apexcode.judge.service.IJudgeService;
import com.apexcode.judge.service.ISandboxService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * @ClassName JudgeServiceImpl
 * @Description
 * @Author ZJX
 * @Date 2025/3/31 16:11
 * @Version 1.0
 **/
@Service
@Slf4j
public class JudgeServiceImpl implements IJudgeService {
    @Autowired
    private ISandboxService sandboxService;

    @Override
    public UserQuestionResultVO doJudgeJavaCode(JudgeSubmitDTO judgeSubmitDTO) {
        SandBoxExecuteResult sandBoxExecuteResult = sandboxService.exeJavaCode
                (judgeSubmitDTO.getUserId(), judgeSubmitDTO.getUserCode(),
                        judgeSubmitDTO.getInputList());
        UserQuestionResultVO userQuestionResultVO = new UserQuestionResultVO();
        if (sandBoxExecuteResult != null && CodeRunStatus.SUCCEED.equals(sandBoxExecuteResult.getRunStatus())) {

        } else {
            userQuestionResultVO.setPass(Constants.FALSE);
            if (sandBoxExecuteResult != null) {
                userQuestionResultVO.setExeMessage(sandBoxExecuteResult.getExeMessage());
            } else {
                userQuestionResultVO.setExeMessage(CodeRunStatus.UNKNOWN_FAILED.getMsg());
            }
            userQuestionResultVO.setScore(JudgeConstants.ERROR_SCORE);
        }

        return null;
    }
}
