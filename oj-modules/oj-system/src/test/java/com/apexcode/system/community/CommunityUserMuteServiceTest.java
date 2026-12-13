package com.apexcode.system.community;

import com.apexcode.common.core.enums.UserIdentity;
import com.apexcode.common.mybatis.message.InboxNotificationService;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.common.security.service.TokenService;
import com.apexcode.system.community.mapper.CommunityAuditMapper;
import com.apexcode.system.community.mapper.CommunityMuteMapper;
import com.apexcode.system.community.service.CommunityUserMuteService;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class CommunityUserMuteServiceTest {
    private final CommunityMuteMapper mapper = mock(CommunityMuteMapper.class);
    private final CommunityAuditMapper audit = mock(CommunityAuditMapper.class);
    private final TokenService tokens = mock(TokenService.class);
    private final InboxNotificationService notifications = mock(InboxNotificationService.class);
    private final CommunityUserMuteService service = new CommunityUserMuteService(mapper, audit, tokens, notifications);

    @Test
    void muteSerializesAgainstTheMutedUsersWritesAndAcceptsUpdatedRowCount() {
        when(tokens.requireUser(UserIdentity.ADMIN)).thenReturn(900L);
        when(mapper.isFuture(any(LocalDateTime.class))).thenReturn(true);
        when(mapper.lockUser(17L)).thenReturn(17L);
        when(mapper.upsert(eq(17L), any(LocalDateTime.class), anyString(), eq(900L))).thenReturn(2);
        when(audit.insert(anyLong(), eq(900L), anyString(), anyString(), eq(17L), isNull(), anyString()))
                .thenReturn(1);
        var request = new com.apexcode.system.community.model.CommunityModerationModels.MuteRequest();
        request.setExpiresAt(LocalDateTime.now().plusHours(3));
        request.setReason("重复发送广告链接");

        service.mute(17L, request);

        InOrder order = inOrder(mapper);
        order.verify(mapper).lockUser(17L);
        order.verify(mapper).isFuture(request.getExpiresAt());
        order.verify(mapper).upsert(eq(17L), any(LocalDateTime.class), anyString(), eq(900L));
        verify(notifications).notifyUser(eq(900L), eq(17L), anyString(), anyString());
    }

    @Test
    void invalidExpiryIsRejectedBeforeAnyMuteWrite() {
        when(tokens.requireUser(UserIdentity.ADMIN)).thenReturn(900L);
        when(mapper.lockUser(17L)).thenReturn(17L);
        when(mapper.isFuture(any(LocalDateTime.class))).thenReturn(false);
        var request = new com.apexcode.system.community.model.CommunityModerationModels.MuteRequest();
        request.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        request.setReason("不当内容");

        assertThrows(ServiceException.class, () -> service.mute(17L, request));
        verify(mapper).isFuture(request.getExpiresAt());
        verify(mapper, never()).upsert(anyLong(), any(), anyString(), anyLong());
    }
}
