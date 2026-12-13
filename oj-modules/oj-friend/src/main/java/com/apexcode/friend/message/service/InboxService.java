package com.apexcode.friend.message.service;

import com.apexcode.common.core.constants.Constants;
import com.apexcode.common.core.utils.ThreadLocalUtil;
import com.apexcode.friend.message.mapper.UserMessageMapper;
import com.apexcode.friend.message.model.InboxRequests.BatchMessageRequest;
import com.apexcode.friend.message.model.InboxRequests.UserMessageQueryDTO;
import com.apexcode.friend.message.model.UserMessageVO;
import com.github.pagehelper.PageHelper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class InboxService {
    private final UserMessageMapper mapper;

    public List<UserMessageVO> list(UserMessageQueryDTO query) {
        Long userId = currentUser();
        if (userId == null || (query.getFrom() != null && query.getTo() != null
                && query.getFrom().isAfter(query.getTo()))) return List.of();
        PageHelper.startPage(query.safePageNum(), query.safePageSize());
        return mapper.selectInbox(userId, query);
    }

    public UserMessageVO open(Long messageId) {
        Long userId = currentUser();
        if (userId == null || messageId == null || messageId < 1) return null;
        var detail = mapper.selectDetail(userId, messageId);
        if (detail != null && !detail.isRead()) {
            mapper.markDetailRead(userId, messageId);
            detail.setRead(true);
        }
        return detail;
    }

    public long unreadCount() {
        Long userId = currentUser();
        return userId == null ? 0 : mapper.countUnread(userId);
    }

    public enum Action { READ, DELETE, RESTORE }

    public boolean change(Action action, Long id) {
        Long uid = currentUser();
        if (uid == null) return false;
        return switch (action) {
            case READ -> id != null && mapper.markRead(uid, id) > 0;
            case DELETE -> id != null && mapper.deleteForUser(uid, id) > 0;
            case RESTORE -> mapper.restoreForUser(uid, id) > 0;
        };
    }

    public boolean readAll() {
        Long uid = currentUser();
        if (uid == null) return false;
        mapper.markAllRead(uid);
        return true;
    }

    public boolean deleteAll() {
        Long uid = currentUser();
        if (uid == null) return false;
        mapper.deleteAllForUser(uid);
        return true;
    }

    // null 表示无效请求。有效批次即使未命中任何消息，也应返回实际数量 0。
    public Integer batch(Action action, BatchMessageRequest batch) {
        Long uid = currentUser();
        if (uid == null || batch == null || !batch.isValid()) return null;
        List<Long> ids = batch.getMessageIds();
        return switch (action) {
            case READ -> mapper.markBatchRead(uid, ids);
            case DELETE -> mapper.deleteBatchForUser(uid, ids);
            case RESTORE -> mapper.restoreBatchForUser(uid, ids);
        };
    }

    private Long currentUser() {
        return ThreadLocalUtil.get(Constants.USER_ID, Long.class);
    }
}
