package com.apexcode.friend.controller.user;

import com.apexcode.common.core.constants.Constants;
import com.apexcode.common.core.controller.BaseController;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.common.core.utils.ThreadLocalUtil;
import com.apexcode.friend.domain.user.vo.UserMessageVO;
import com.apexcode.friend.domain.user.dto.UserMessageQueryDTO;
import com.apexcode.friend.domain.user.dto.MessageBatchActionDTO;
import com.apexcode.friend.mapper.user.UserMessageMapper;
import com.github.pagehelper.PageHelper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import com.apexcode.common.core.domain.R;

@RestController
@RequestMapping("/user/message")
public class UserMessageController extends BaseController {
    private final UserMessageMapper mapper;

    public UserMessageController(UserMessageMapper mapper) {
        this.mapper = mapper;
    }

    @GetMapping("/list")
    public TableDataInfo list(UserMessageQueryDTO query) {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        if (userId == null) {
            return TableDataInfo.empty();
        }
        if (query.getFrom() != null && query.getTo() != null && query.getFrom().isAfter(query.getTo())) {
            return TableDataInfo.empty();
        }
        PageHelper.startPage(query.safePageNum(), query.safePageSize());
        return getTableDataInfo(mapper.selectInbox(userId, query));
    }

    @GetMapping("/detail")
    public com.apexcode.common.core.domain.R<com.apexcode.friend.domain.user.vo.UserMessageVO> detail(
            @RequestParam Long messageId) {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        if (userId == null || messageId == null || messageId < 1) {
            return com.apexcode.common.core.domain.R.fail();
        }
        var detail = mapper.selectDetail(userId, messageId);
        if (detail == null) return com.apexcode.common.core.domain.R.fail();
        if (!detail.isRead()) {
            mapper.markDetailRead(userId, messageId);
            detail.setRead(true);
        }
        return com.apexcode.common.core.domain.R.ok(detail);
    }

    @GetMapping("/unread-count")
    public long unreadCount() {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        return userId == null ? 0 : mapper.countUnread(userId);
    }

    @PostMapping("/read")
    public R<Void> markRead(@RequestParam Long messageId) {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        return userId != null && messageId != null && mapper.markRead(userId, messageId) > 0
                ? R.ok() : R.fail();
    }

    @PostMapping("/read-all")
    public R<Void> markAllRead() {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        if (userId == null) return R.fail();
        mapper.markAllRead(userId);
        return R.ok();
    }

    @PostMapping("/delete")
    public R<Void> delete(@RequestParam Long messageId) {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        return userId != null && messageId != null && mapper.deleteForUser(userId, messageId) > 0
                ? R.ok() : R.fail();
    }

    @PostMapping("/delete-all")
    public R<Void> deleteAll() {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        if (userId == null) return R.fail();
        mapper.deleteAllForUser(userId);
        return R.ok();
    }

    @PostMapping("/restore")
    public R<Void> restore(@RequestParam Long messageId) {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        return userId != null && mapper.restoreForUser(userId, messageId) > 0 ? R.ok() : R.fail();
    }

    @PostMapping("/batch/read")
    public R<Integer> markBatchRead(@org.springframework.web.bind.annotation.RequestBody MessageBatchActionDTO action) {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        if (userId == null || action == null || !action.isValid()) return R.fail();
        return R.ok(mapper.markBatchRead(userId, action.getMessageIds()));
    }

    @PostMapping("/batch/delete")
    public R<Integer> deleteBatch(@org.springframework.web.bind.annotation.RequestBody MessageBatchActionDTO action) {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        if (userId == null || action == null || !action.isValid()) return R.fail();
        return R.ok(mapper.deleteBatchForUser(userId, action.getMessageIds()));
    }

    @PostMapping("/batch/restore")
    public R<Integer> restoreBatch(@org.springframework.web.bind.annotation.RequestBody MessageBatchActionDTO action) {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        if (userId == null || action == null || !action.isValid()) return R.fail();
        return R.ok(mapper.restoreBatchForUser(userId, action.getMessageIds()));
    }
}
