package com.apexcode.friend.controller.user;

import com.apexcode.common.core.constants.Constants;
import com.apexcode.common.core.controller.BaseController;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.common.core.utils.ThreadLocalUtil;
import com.apexcode.friend.domain.user.vo.UserMessageVO;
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
    public TableDataInfo list(Integer pageNum, Integer pageSize, Boolean read) {
        Long userId = ThreadLocalUtil.get(Constants.USER_ID, Long.class);
        if (userId == null) {
            return TableDataInfo.empty();
        }
        PageHelper.startPage(pageNum == null || pageNum < 1 ? 1 : pageNum,
                pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, 100));
        return getTableDataInfo(mapper.selectInbox(userId, read));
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
}
