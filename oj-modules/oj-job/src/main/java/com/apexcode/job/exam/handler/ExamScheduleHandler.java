package com.apexcode.job.exam.handler;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollectionUtil;
import com.apexcode.common.core.constants.CacheConstants;
import com.apexcode.common.core.enums.PublicationStatus;
import com.apexcode.common.redis.service.RedisService;
import com.apexcode.job.exam.mapper.ExamMapper;
import com.apexcode.job.exam.model.Exam;
import com.apexcode.job.exam.settlement.ExamSettlementService;
import com.apexcode.job.exam.settlement.ExamSettlementService.SettlementResult;
import com.apexcode.job.message.model.Message;
import com.apexcode.job.message.model.MessageText;
import com.apexcode.job.message.model.MessageTextVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.xxl.job.core.handler.annotation.XxlJob;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Slf4j
@RequiredArgsConstructor
public class ExamScheduleHandler {

    private final TransactionTemplate transactions;
    private final ExamMapper examMapper;
    private final ExamSettlementService settlement;
    private final RedisService redisService;
    private final MeterRegistry meterRegistry;

    @XxlJob("examListOrganizeHandler")
    public void examListOrganizeHandler() {
        // 两个列表共用同一个时间边界，结束时刻归入历史竞赛。
        log.info("*** examListOrganizeHandler ***");
        LocalDateTime cutoff = LocalDateTime.now();
        List<Exam> unfinished = examMapper.selectList(new LambdaQueryWrapper<Exam>()
                .select(Exam::getExamId, Exam::getTitle, Exam::getStartTime, Exam::getEndTime)
                .gt(Exam::getEndTime, cutoff)
                .eq(Exam::getStatus, PublicationStatus.PUBLISHED.code())
                .orderByDesc(Exam::getCreateTime));
        refreshCache(unfinished, CacheConstants.EXAM_UNFINISHED_LIST);

        List<Exam> historyList = examMapper.selectList(new LambdaQueryWrapper<Exam>()
                .select(Exam::getExamId, Exam::getTitle, Exam::getStartTime, Exam::getEndTime)
                .le(Exam::getEndTime, cutoff)
                .eq(Exam::getStatus, PublicationStatus.PUBLISHED.code())
                .orderByDesc(Exam::getCreateTime));

        refreshCache(historyList, CacheConstants.EXAM_HISTORY_LIST);
        log.info("*** examListOrganizeHandler 统计结束 ***");
    }

    @XxlJob("examResultHandler")
    public void examResultHandler() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime windowStart = now.minusDays(1); // 昨天
        List<Exam> examList = examMapper.selectList(new LambdaQueryWrapper<Exam>()
                .select(Exam::getExamId, Exam::getTitle)
                .eq(Exam::getStatus, PublicationStatus.PUBLISHED.code())
                .ge(Exam::getEndTime, windowStart)
                .le(Exam::getEndTime, now));
        for (Exam exam : examList) {
            long startedAt = System.nanoTime();
            try {
                SettlementResult result = transactions.execute(status -> settlement.settle(exam));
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

    private void publishCache(Long examId, SettlementResult result) {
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
