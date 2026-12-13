package com.apexcode.common.mybatis.message;

import com.apexcode.common.mybatis.message.mapper.InboxNotificationMapper.Delivery;
import com.apexcode.common.mybatis.message.mapper.InboxNotificationMapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 以调用方事务投递一条既有站内消息。正文由调用方构造，禁止在此传递私有内容。 */
public class InboxNotificationService {
    private static final int MESSAGE_TITLE_LIMIT = 100;
    private static final int MESSAGE_CONTENT_LIMIT = 200;

    private final InboxNotificationMapper mapper;

    public InboxNotificationService(InboxNotificationMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void notifyUser(long senderId, long recipientId, String title, String content) {
        // 两端账号属于不同的身份空间，用户互动由发起方排除自己。
        String safeTitle = fit(title, MESSAGE_TITLE_LIMIT);
        String safeContent = fit(content, MESSAGE_CONTENT_LIMIT);
        long textId = IdWorker.getId();
        if (mapper.insertText(textId, safeTitle, safeContent, senderId) != 1) {
            throw new IllegalStateException("站内消息正文写入失败");
        }
        int inserted = mapper.insertDeliveries(List.of(new Delivery(
                IdWorker.getId(), textId, senderId, recipientId, senderId)));
        if (inserted != 1) throw new IllegalStateException("站内消息投递失败");
    }

    private static String fit(String value, int limit) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("通知文案不能为空");
        return value.codePointCount(0, value.length()) <= limit
                ? value : value.substring(0, value.offsetByCodePoints(0, limit));
    }
}
