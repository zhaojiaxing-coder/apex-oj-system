package com.apexcode.judge.service.impl;

import com.apexcode.api.domain.dto.JudgeSubmitDTO;
import com.apexcode.api.domain.vo.UserQuestionResultVO;
import com.apexcode.judge.service.IJudgeService;
import lombok.extern.slf4j.Slf4j;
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
    @Override
    public UserQuestionResultVO doJudgeJavaCode(JudgeSubmitDTO judgeSubmitDTO) {
        return null;
    }
}
