package com.apexcode.friend.service.user.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONException;
import cn.hutool.json.JSONUtil;
import com.alibaba.fastjson2.JSON;
import com.apexcode.api.RemoteJudgeService;
import com.apexcode.api.domain.UserExeResult;
import com.apexcode.api.domain.dto.JudgeSubmitDTO;
import com.apexcode.api.domain.vo.UserQuestionResultVO;
import com.apexcode.common.core.constants.Constants;
import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.enums.ProgramType;
import com.apexcode.common.core.enums.QuestionResType;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.core.utils.ThreadLocalUtil;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.friend.domain.question.Question;
import com.apexcode.friend.domain.question.QuestionCase;
import com.apexcode.friend.domain.user.UserSubmit;
import com.apexcode.friend.domain.user.dto.UserSubmitDTO;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.apexcode.friend.mapper.question.QuestionMapper;
import com.apexcode.friend.mapper.user.UserSubmitMapper;
import com.apexcode.friend.rabbitmq.JudgeProducer;
import com.apexcode.friend.service.user.IUserQuestionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @ClassName UserQuestionServiceImpl
 * @Description
 * @Author ZJX
 * @Date 2025/3/28 12:47
 * @Version 1.0
 **/
@Service
public class UserQuestionServiceImpl implements IUserQuestionService {
    @Autowired
    private QuestionMapper questionMapper;

    @Autowired
    private RemoteJudgeService remoteJudgeService;

    @Autowired
    private JudgeProducer judgeProducer;

    @Autowired
    private UserSubmitMapper userSubmitMapper;

    @Autowired
    private SubmitGuard submitGuard;

    @Override
    public R<UserQuestionResultVO> submit(UserSubmitDTO submitDTO) {
//        根据语言类型 执行对应方法
        Integer programType = submitDTO.getProgramType();
        if (ProgramType.JAVA.getValue().equals(programType)){
            // 按照java逻辑处理
            JudgeSubmitDTO judgeSubmitDTO = buildJudgeSubmitDTO(submitDTO);
            submitGuard.check(judgeSubmitDTO);
            return remoteJudgeService.doJudgeJavaCode(judgeSubmitDTO);
        }
        throw new ServiceException(ResultCode.FAILED_NOT_SUPPORT_PROGRAM);
    }

    @Override
    public boolean rabbitSubmit(UserSubmitDTO submitDTO) {
        Integer programType = submitDTO.getProgramType();
        if (ProgramType.JAVA.getValue().equals(programType)) {
            //按照java逻辑处理
            JudgeSubmitDTO judgeSubmitDTO = buildJudgeSubmitDTO(submitDTO);
            submitGuard.check(judgeSubmitDTO);
            judgeProducer.produceMsg(judgeSubmitDTO);
            return true;
        }
        throw new ServiceException(ResultCode.FAILED_NOT_SUPPORT_PROGRAM);
    }

    @Override
    public UserQuestionResultVO exeResult(Long examId, Long questionId, String currentTime) {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        if (userId == null || questionId == null) {
            throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        }
        UserSubmit userSubmit = userSubmitMapper.selectCurrentUserSubmit(userId, examId, questionId, currentTime);
        UserQuestionResultVO resultVO = new UserQuestionResultVO();
        if (userSubmit == null) {
            // 还没有落库结果：告诉前端判题中，而不是解引用 null
            resultVO.setPass(QuestionResType.IN_JUDGE.getValue());
        } else {
            resultVO.setPass(userSubmit.getPass());
            resultVO.setScore(userSubmit.getScore());
            resultVO.setExeMessage(userSubmit.getExeMessage());
            if (StrUtil.isNotEmpty(userSubmit.getCaseJudgeRes())) {
                resultVO.setUserExeResultList(JSON.parseArray(userSubmit.getCaseJudgeRes(), UserExeResult.class));
            }
        }
        return resultVO;
    }

    private JudgeSubmitDTO buildJudgeSubmitDTO(UserSubmitDTO submitDTO) {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        Long questionId = submitDTO.getQuestionId();
        Long examId = submitDTO.getExamId();
        if (userId == null || questionId == null || StrUtil.isBlank(submitDTO.getUserCode())) {
            throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        }
        if (examId != null && !userSubmitMapper.canSubmit(userId, examId, questionId)) {
            throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        }

        // 编辑题目后搜索索引可能滞后，判题统一读取当前题目。
        Question question = questionMapper.selectById(questionId);
        if (question == null) {
            throw new ServiceException(ResultCode.FAILED_NOT_EXISTS);
        }
        JudgeSubmitDTO request = BeanUtil.copyProperties(question, JudgeSubmitDTO.class);
        request.setSubmitId(IdWorker.getId());
        request.setUserId(userId);
        request.setExamId(examId);
        request.setProgramType(submitDTO.getProgramType());
        if (StrUtil.isBlank(question.getMainFuc()) || StrUtil.isBlank(question.getQuestionCase())) {
            throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        }
        request.setUserCode(codeConnect(submitDTO.getUserCode(), question.getMainFuc()));
        try {
            List<QuestionCase> cases = JSONUtil.toList(question.getQuestionCase(), QuestionCase.class);
            if (cases == null || cases.stream().anyMatch(java.util.Objects::isNull)) {
                throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
            }
            request.setInputList(cases.stream().map(QuestionCase::getInput).toList());
            request.setOutputList(cases.stream().map(QuestionCase::getOutput).toList());
            request.validate();
        } catch (JSONException | IllegalArgumentException e) {
            throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        }
        return request;
    }

    private String codeConnect(String userCode, String mainFunc) {
        String targetCharacter = "}";
        int targetLastIndex = userCode.lastIndexOf(targetCharacter);
        if (targetLastIndex != -1) {
            return userCode.substring(0, targetLastIndex) + "\n" + mainFunc + "\n" + userCode.substring(targetLastIndex);
        }
        throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
    }
}
