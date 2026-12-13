package com.apexcode.job.handler;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import com.apexcode.common.core.constants.CacheConstants;
import com.apexcode.common.core.constants.Constants;
import com.apexcode.common.redis.service.RedisService;
import com.apexcode.job.domain.exam.Exam;
import com.apexcode.job.domain.message.Message;
import com.apexcode.job.domain.message.MessageText;
import com.apexcode.job.domain.message.vo.MessageTextVO;
import com.apexcode.job.domain.user.UserScore;
import com.apexcode.job.mapper.exam.ExamMapper;
import com.apexcode.job.mapper.user.UserExamMapper;
import com.apexcode.job.mapper.user.UserSubmitMapper;
import com.apexcode.job.service.IMessageService;
import com.apexcode.job.service.IMessageTextService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import io.micrometer.core.instrument.MeterRegistry;

import java.time.LocalDateTime;
import java.util.*;

/**
 * @ClassName ExamXxlJob
 * @Description
 * @Author ZJX
 * @Date 2025/3/19 18:20
 * @Version 1.0
 **/

@Component
@Slf4j
public class ExamXxlJob {

    @Autowired
    private TransactionTemplate transactions;

    @Autowired
    private ExamMapper examMapper;

    @Autowired
    private UserExamMapper userExamMapper;

    @Autowired
    private UserSubmitMapper userSubmitMapper;

    @Autowired
    private IMessageTextService messageTextService;

    @Autowired
    private IMessageService messageService;

    @Autowired
    private RedisService redisService;

    @Autowired
    private MeterRegistry meterRegistry;

    @XxlJob("examListOrganizeHandler")
    public void examListOrganizeHandler() {
        //  统计哪些竞赛应该存入未完赛的列表中  哪些竞赛应该存入历史竞赛列表中   统计出来了之后，再存入对应的缓存中
        log.info("*** examListOrganizeHandler ***");
        LocalDateTime cutoff = LocalDateTime.now();
        List<Exam> unFinishList = examMapper.selectList(new LambdaQueryWrapper<Exam>()
                .select(Exam::getExamId, Exam::getTitle, Exam::getStartTime, Exam::getEndTime)
                .gt(Exam::getEndTime, cutoff)
                .eq(Exam::getStatus, Constants.TRUE)
                .orderByDesc(Exam::getCreateTime));
        refreshCache(unFinishList, CacheConstants.EXAM_UNFINISHED_LIST);

        List<Exam> historyList = examMapper.selectList(new LambdaQueryWrapper<Exam>()
                .select(Exam::getExamId, Exam::getTitle, Exam::getStartTime, Exam::getEndTime)
                .le(Exam::getEndTime, cutoff)
                .eq(Exam::getStatus, Constants.TRUE)
                .orderByDesc(Exam::getCreateTime));

        refreshCache(historyList, CacheConstants.EXAM_HISTORY_LIST);
        log.info("*** examListOrganizeHandler 统计结束 ***");
    }

    @XxlJob("examResultHandler")
    public void examResultHandler() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime minusDateTime = now.minusDays(1); // 昨天
        List<Exam> examList = examMapper.selectList(new LambdaQueryWrapper<Exam>()
                .select(Exam::getExamId, Exam::getTitle)
                .eq(Exam::getStatus, Constants.TRUE)
                .ge(Exam::getEndTime, minusDateTime)
                .le(Exam::getEndTime, now));
        for (Exam exam : examList) {
            long startedAt = System.nanoTime();
            try {
                Settlement result = transactions.execute(status -> settle(exam));
                if (result != null) {
                    publishCache(exam.getExamId(), result);
                }
                meterRegistry.counter("apex.exam.settlements", "result", "success").increment();
            } catch (RuntimeException e) {
                // 单场失败不阻塞后续竞赛；下一轮调度会重试，已提交的排名不会重复通知。
                meterRegistry.counter("apex.exam.settlements", "result", "failed").increment();
                log.error("竞赛结算失败 examId={}", exam.getExamId(), e);
            } finally {
                meterRegistry.timer("apex.exam.settlement.duration").record(System.nanoTime() - startedAt,
                        java.util.concurrent.TimeUnit.NANOSECONDS);
            }
        }
    }

    private record Settlement(List<UserScore> scores, List<Message> messages, List<MessageText> texts) {}

    private Settlement settle(Exam exam) {
        // 同一场比赛的两个调度实例依次读取上次已提交的排名。
        if (userExamMapper.lockFinishedExam(exam.getExamId()) == null) {
            return null;
        }
        List<UserScore> scores = userSubmitMapper.selectUserScoreList(exam.getExamId());
        List<MessageText> texts = new ArrayList<>();
        List<Message> messages = new ArrayList<>();
        for (int i = 0; i < scores.size(); i++) {
            UserScore score = scores.get(i);
            int rank = i + 1;
            boolean rankChanged = !Objects.equals(score.getExamRank(), rank);
            score.setExamRank(rank);
            userExamMapper.updateUserScoreAndRank(score);
            if (!rankChanged) {
                continue;
            }

            MessageText text = new MessageText();
            text.setMessageTitle(exam.getTitle() + "——排名情况");
            text.setMessageContent("您在竞赛《" + exam.getTitle() + "》中排名第" + rank + "名。");
            text.setCreateBy(Constants.SYSTEM_USER_ID);
            texts.add(text);

            Message message = new Message();
            message.setSendId(Constants.SYSTEM_USER_ID);
            message.setCreateBy(Constants.SYSTEM_USER_ID);
            message.setRecId(score.getUserId());
            messages.add(message);
        }
        if (!texts.isEmpty()) {
            if (!messageTextService.batchInsert(texts)) {
                throw new IllegalStateException("保存竞赛消息内容失败");
            }
            for (int i = 0; i < messages.size(); i++) {
                messages.get(i).setTextId(texts.get(i).getTextId());
            }
            if (!messageService.batchInsert(messages)) {
                throw new IllegalStateException("保存竞赛消息失败");
            }
        }
        return new Settlement(scores, messages, texts);
    }

    private void publishCache(Long examId, Settlement result) {
        String rankKey = getExamRankListKey(examId);
        redisService.replaceList(rankKey, result.scores());
        if (result.messages().isEmpty()) {
            return;
        }
        Map<String, MessageTextVO> details = new HashMap<>();
        for (MessageText text : result.texts()) {
            details.put(getMsgDetailKey(text.getTextId()), BeanUtil.copyProperties(text, MessageTextVO.class));
        }
        redisService.multiSet(details);
        for (Message message : result.messages()) {
            redisService.rightPushAll(getUserMsgListKey(message.getRecId()), List.of(message.getTextId()));
        }
    }

    public void refreshCache(List<Exam> examList, String examListKey) {
        if (CollectionUtil.isEmpty(examList)) {
            redisService.deleteObject(examListKey);
            return;
        }

        Map<String, Exam> examMap = new HashMap<>();
        List<Long> examIdList = new ArrayList<>();
        for (Exam exam : examList) {
            examMap.put(getDetailKey(exam.getExamId()), exam);
            examIdList.add(exam.getExamId());
        }
        redisService.multiSet(examMap);  //刷新详情缓存
        redisService.replaceList(examListKey, examIdList);
    }

    private String getDetailKey(Long examId) {
        return CacheConstants.EXAM_DETAIL + examId;
    }

    private String getUserMsgListKey(Long userId) {
        return CacheConstants.USER_MESSAGE_LIST + userId;
    }

    private String getMsgDetailKey(Long textId) {
        return CacheConstants.MESSAGE_DETAIL + textId;
    }

    private String getExamRankListKey(Long examId) {
        return CacheConstants.EXAM_RANK_LIST + examId;
    }
}
