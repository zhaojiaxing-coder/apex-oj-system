package com.apexcode.friend.message.web;

import com.apexcode.common.core.controller.BaseController;
import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.friend.message.model.InboxRequests.BatchMessageRequest;
import com.apexcode.friend.message.model.InboxRequests.UserMessageQueryDTO;
import com.apexcode.friend.message.model.UserMessageVO;
import com.apexcode.friend.message.service.InboxService;
import com.apexcode.friend.message.service.InboxService.Action;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/user/message")
public class InboxController extends BaseController {
    private final InboxService inbox;

    @GetMapping("/list")
    public TableDataInfo list(UserMessageQueryDTO query) {
        return getTableDataInfo(inbox.list(query));
    }

    @GetMapping("/detail")
    public R<UserMessageVO> detail(
            @RequestParam Long messageId) {
        UserMessageVO detail = inbox.open(messageId);
        return detail == null ? R.fail() : R.ok(detail);
    }

    @GetMapping("/unread-count")
    public long unreadCount() {
        return inbox.unreadCount();
    }

    @PostMapping("/read")
    public R<Void> markRead(@RequestParam Long messageId) {
        return toR(inbox.change(Action.READ, messageId));
    }

    @PostMapping("/read-all")
    public R<Void> markAllRead() {
        return toR(inbox.readAll());
    }

    @PostMapping("/delete")
    public R<Void> delete(@RequestParam Long messageId) {
        return toR(inbox.change(Action.DELETE, messageId));
    }

    @PostMapping("/delete-all")
    public R<Void> deleteAll() {
        return toR(inbox.deleteAll());
    }

    @PostMapping("/restore")
    public R<Void> restore(@RequestParam Long messageId) {
        return toR(inbox.change(Action.RESTORE, messageId));
    }

    @PostMapping("/batch/read")
    public R<Integer> markBatchRead(@RequestBody BatchMessageRequest action) {
        Integer count = inbox.batch(Action.READ, action);
        return count == null ? R.fail() : R.ok(count);
    }

    @PostMapping("/batch/delete")
    public R<Integer> deleteBatch(@RequestBody BatchMessageRequest action) {
        Integer count = inbox.batch(Action.DELETE, action);
        return count == null ? R.fail() : R.ok(count);
    }

    @PostMapping("/batch/restore")
    public R<Integer> restoreBatch(@RequestBody BatchMessageRequest action) {
        Integer count = inbox.batch(Action.RESTORE, action);
        return count == null ? R.fail() : R.ok(count);
    }
}
