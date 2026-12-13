package com.apexcode.job.exam.settlement;

import com.apexcode.common.core.constants.Constants;
import com.apexcode.job.exam.mapper.ExamScoreMapper;
import com.apexcode.job.exam.mapper.UserExamMapper;
import com.apexcode.job.exam.model.Exam;
import com.apexcode.job.exam.model.ExamStanding;
import com.apexcode.job.message.model.Message;
import com.apexcode.job.message.model.MessageText;
import com.apexcode.job.message.service.RankNotificationWriter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** 调用方负责每场竞赛的事务，排名与消息一起写入。 */
@Component
@RequiredArgsConstructor
public class ExamSettlementService {
    private final UserExamMapper userExamMapper;
    private final ExamScoreMapper examScoreMapper;
    private final RankNotificationWriter notifications;

    public record SettlementResult(List<ExamStanding> scores, List<Message> messages, List<MessageText> texts) {}

    // 排序由查询决定（分数降序、用户 ID 升序），同分也占用独立名次。
    record RankDecision(int rank, boolean changed) {
        static RankDecision forPosition(ExamStanding score, int index) {
            int rank = index + 1;
            return new RankDecision(rank, !Objects.equals(score.getExamRank(), rank));
        }
    }

    public SettlementResult settle(Exam exam) {
        // 同一场比赛的两个调度实例依次读取上次已提交的排名。
        if (userExamMapper.lockFinishedExam(exam.getExamId()) == null) {
            return null;
        }
        List<ExamStanding> scores = examScoreMapper.selectUserScoreList(exam.getExamId());
        List<MessageText> texts = new ArrayList<>();
        List<Message> messages = new ArrayList<>();
        for (int i = 0; i < scores.size(); i++) {
            ExamStanding score = scores.get(i);
            RankDecision decision = RankDecision.forPosition(score, i);
            score.setExamRank(decision.rank());
            userExamMapper.updateUserScoreAndRank(score);
            if (!decision.changed()) continue;

            MessageText text = new MessageText();
            text.setMessageTitle(exam.getTitle() + "——排名情况");
            text.setMessageContent("您在竞赛《" + exam.getTitle() + "》中排名第" + decision.rank() + "名。");
            text.setCreateBy(Constants.SYSTEM_USER_ID);
            texts.add(text);

            Message message = new Message();
            message.setSendId(Constants.SYSTEM_USER_ID);
            message.setCreateBy(Constants.SYSTEM_USER_ID);
            message.setRecId(score.getUserId());
            messages.add(message);
        }
        notifications.save(texts, messages);
        return new SettlementResult(scores, messages, texts);
    }
}
