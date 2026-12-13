package com.apexcode.job.message.service;

import com.apexcode.job.message.mapper.MessageMapper;
import com.apexcode.job.message.mapper.MessageTextMapper;
import com.apexcode.job.message.model.Message;
import com.apexcode.job.message.model.MessageText;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/** 按排名变化的顺序配对消息正文与收件人，由上层单场结算事务统一提交。 */
@Service
@RequiredArgsConstructor
public class RankNotificationWriter {
    private final TextBatch texts;
    private final DeliveryBatch deliveries;

    public void save(List<MessageText> contents, List<Message> messages) {
        if (contents.isEmpty()) return;
        if (!texts.insert(contents)) {
            throw new IllegalStateException("保存竞赛消息内容失败");
        }
        for (int i = 0; i < messages.size(); i++) {
            messages.get(i).setTextId(contents.get(i).getTextId());
        }
        if (!deliveries.insert(messages)) {
            throw new IllegalStateException("保存竞赛消息失败");
        }
    }

    @Service
    public static class TextBatch extends ServiceImpl<MessageTextMapper, MessageText> {
        public boolean insert(List<MessageText> contents) {
            return saveBatch(contents);
        }
    }

    @Service
    public static class DeliveryBatch extends ServiceImpl<MessageMapper, Message> {
        public boolean insert(List<Message> messages) {
            return saveBatch(messages);
        }
    }
}
