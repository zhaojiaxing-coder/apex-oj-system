package com.apexcode.judge.rabbitmq;


import com.apexcode.api.domain.dto.JudgeSubmitDTO;
import com.apexcode.common.core.constants.RabbitMQConstants;
import com.apexcode.judge.service.IJudgeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class JudgeConsumer {

    @Autowired
    private IJudgeService judgeService;

    @RabbitListener(queues = RabbitMQConstants.OJ_WORK_QUEUE)
    public void consume(JudgeSubmitDTO judgeSubmitDTO) {
        log.info("收到判题消息 userId={}, questionId={}, examId={}", judgeSubmitDTO.getUserId(),
                judgeSubmitDTO.getQuestionId(), judgeSubmitDTO.getExamId());
        judgeService.doJudgeJavaCode(judgeSubmitDTO);
    }
}
