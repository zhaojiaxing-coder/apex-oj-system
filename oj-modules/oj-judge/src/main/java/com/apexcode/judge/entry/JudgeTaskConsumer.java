package com.apexcode.judge.entry;

import com.apexcode.api.domain.dto.JudgeSubmitDTO;
import com.apexcode.common.core.constants.RabbitMQConstants;
import com.apexcode.judge.evaluation.JudgingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class JudgeTaskConsumer {

    private final JudgingService judgeService;

    @RabbitListener(queues = RabbitMQConstants.OJ_WORK_QUEUE)
    public void consume(JudgeSubmitDTO request) {
        log.info("收到判题消息 userId={}, questionId={}, examId={}", request.getUserId(),
                request.getQuestionId(), request.getExamId());
        judgeService.doJudgeJavaCode(request);
    }
}
