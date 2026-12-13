package com.apexcode.friend.message;

import com.apexcode.common.core.constants.Constants;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.core.utils.ThreadLocalUtil;
import com.apexcode.friend.message.mapper.UserMessageMapper;
import com.apexcode.friend.message.model.InboxRequests.BatchMessageRequest;
import com.apexcode.friend.message.model.UserMessageVO;
import com.apexcode.friend.message.service.InboxService;
import com.apexcode.friend.message.web.InboxController;
import org.junit.jupiter.api.*;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InboxBehaviorTest {
    private final UserMessageMapper mapper = mock(UserMessageMapper.class);
    private final InboxController inbox = new InboxController(new InboxService(mapper));

    @BeforeEach void login() { ThreadLocalUtil.set(Constants.USER_ID, 17L); }
    @AfterEach void logout() { ThreadLocalUtil.remove(); }

    @Test void zeroAffectedRowsHaveThreeDistinctHttpContracts() {
        BatchMessageRequest batch = new BatchMessageRequest();
        batch.setMessageIds(List.of(4L));
        assertEquals(ResultCode.FAILED.getCode(), inbox.markRead(4L).getCode());
        assertEquals(ResultCode.SUCCESS.getCode(), inbox.markAllRead().getCode());
        assertEquals(0, inbox.markBatchRead(batch).getData());
        verify(mapper).markBatchRead(17L, List.of(4L));
    }

    @Test void openingAnUnreadDetailMarksItOnce() {
        when(mapper.selectDetail(17L, 4L)).thenReturn(new UserMessageVO());
        assertTrue(inbox.detail(4L).getData().isRead());
        assertTrue(inbox.detail(4L).getData().isRead());
        verify(mapper).markDetailRead(17L, 4L);
        assertEquals(ResultCode.FAILED.getCode(), inbox.detail(5L).getCode());
    }

    @Test void missingIdentityNeverReachesPersistence() {
        ThreadLocalUtil.remove();
        assertEquals(0L, inbox.unreadCount());
        assertEquals(ResultCode.FAILED.getCode(), inbox.deleteAll().getCode());
        verifyNoInteractions(mapper);
    }
}
