package com.apexcode.job.exam;

import com.apexcode.job.exam.mapper.ExamScoreMapper;
import com.apexcode.job.exam.mapper.UserExamMapper;
import com.apexcode.job.exam.model.Exam;
import com.apexcode.job.exam.model.ExamStanding;
import com.apexcode.job.exam.settlement.ExamSettlementService;
import com.apexcode.job.message.model.MessageText;
import com.apexcode.job.message.service.RankNotificationWriter;
import com.apexcode.job.message.service.RankNotificationWriter.DeliveryBatch;
import com.apexcode.job.message.service.RankNotificationWriter.TextBatch;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SettlementBehaviorTest {
    private final UserExamMapper ranks = mock(UserExamMapper.class);
    private final ExamScoreMapper scores = mock(ExamScoreMapper.class);
    private final TextBatch texts = mock(TextBatch.class);
    private final DeliveryBatch messages = mock(DeliveryBatch.class);
    private final Exam exam = new Exam();

    private ExamSettlementService.SettlementResult settle() {
        var settlement = new ExamSettlementService(ranks, scores, new RankNotificationWriter(texts, messages));
        return settlement.settle(exam);
    }

    @Test void missingLockSkipsAllWrites() {
        when(ranks.lockFinishedExam(9L)).thenReturn(null);
        exam.setExamId(9L);
        assertNull(settle());
        verifyNoInteractions(scores, texts, messages);
    }

    @Test void equalScoresFollowQueryOrderAndOnlyRankChangesNotify() {
        exam.setExamId(9L);
        exam.setTitle("春赛");
        ExamStanding first = new ExamStanding();
        first.setExamRank(1);
        first.setUserId(11L);
        ExamStanding second = new ExamStanding();
        second.setUserId(12L);
        when(ranks.lockFinishedExam(9L)).thenReturn(9L);
        when(scores.selectUserScoreList(9L)).thenReturn(List.of(first, second));
        when(texts.insert(anyList())).thenAnswer(call -> {
            List<MessageText> rows = call.getArgument(0);
            rows.getFirst().setTextId(101L);
            return true;
        });
        when(messages.insert(anyList())).thenReturn(true);
        var result = settle();
        assertEquals(101L, result.messages().getFirst().getTextId());
        assertEquals(2, second.getExamRank());
        var order = inOrder(ranks, texts, messages);
        order.verify(ranks).updateUserScoreAndRank(first);
        order.verify(ranks).updateUserScoreAndRank(second);
        order.verify(texts).insert(argThat(list -> list.size() == 1
                && list.getFirst().getMessageContent().equals("您在竞赛《春赛》中排名第2名。")));
        order.verify(messages).insert(argThat(list -> list.size() == 1 && list.getFirst().getRecId() == 12L));
    }

    @Test void missingTextInsertFailsSettlementBeforeDelivery() {
        exam.setExamId(9L);
        when(ranks.lockFinishedExam(9L)).thenReturn(9L);
        when(scores.selectUserScoreList(9L)).thenReturn(List.of(new ExamStanding()));
        when(texts.insert(anyList())).thenReturn(false);
        assertThrows(IllegalStateException.class, this::settle);
        verifyNoInteractions(messages);
    }
}
