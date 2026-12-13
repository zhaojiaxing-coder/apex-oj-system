package com.apexcode.friend.community;

import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.core.enums.UserIdentity;
import com.apexcode.common.core.enums.UserStatus;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.common.security.service.TokenService;
import com.apexcode.friend.community.access.CommunityAccess;
import com.apexcode.friend.community.access.mapper.CommunityAccessMapper;
import com.apexcode.friend.community.post.mapper.CommunityPostMapper;
import com.apexcode.friend.community.post.model.CommunityPostModels.Detail;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// COMMUNITY_DESIGN 规定禁言与写入使用同一用户行锁，锁帖允许撤销既有互动。
class CommunityVisibilityTest {
    private final TokenService tokens = mock(TokenService.class);
    private final CommunityAccessMapper users = mock(CommunityAccessMapper.class);
    private final CommunityPostMapper posts = mock(CommunityPostMapper.class);
    private final CommunityAccess access = new CommunityAccess(tokens, users, posts);

    @Test
    void blockedAndMutedAreDifferentDecisions() {
        when(tokens.requireUser(UserIdentity.ORDINARY)).thenReturn(4L);
        when(users.lockUserStatus(4)).thenReturn(UserStatus.BLOCKED.getValue(), UserStatus.ACTIVE.getValue());
        when(users.isMuted(4)).thenReturn(true);
        assertEquals(ResultCode.FAILED_USER_BANNED,
                assertThrows(ServiceException.class, access::writer).getResultCode());
        assertEquals(ResultCode.FAILED_COMMUNITY_MUTED,
                assertThrows(ServiceException.class, access::writer).getResultCode());
        var order = inOrder(users);
        order.verify(users, times(2)).lockUserStatus(4);
        order.verify(users).isMuted(4);
    }

    @Test
    void lockedPostAllowsRemovalButNoNewInteraction() {
        var post = new Detail();
        post.setLocked(true);
        when(posts.lockVisiblePost(7, 1)).thenReturn(post);
        assertSame(post, access.visibleForUpdate(7));
        assertEquals(ResultCode.FAILED_CONTENT_LOCKED,
                assertThrows(ServiceException.class, () -> access.openForDiscussion(7)).getResultCode());
    }

    @Test
    void unavailableReviewFailsBeforeAnyContentWrite() {
        assertEquals(ResultCode.FAILED_NOT_EXISTS,
                assertThrows(ServiceException.class, () -> access.openForDiscussion(7)).getResultCode());
    }
}
