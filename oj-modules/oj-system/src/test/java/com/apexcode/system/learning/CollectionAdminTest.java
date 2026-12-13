package com.apexcode.system.learning;

import com.apexcode.common.core.constants.Constants;
import com.apexcode.common.core.domain.LoginUser;
import com.apexcode.common.core.enums.UserIdentity;
import com.apexcode.common.core.utils.ThreadLocalUtil;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.common.security.service.TokenService;
import com.apexcode.system.domain.learning.LearningCollectionDTO;
import com.apexcode.system.mapper.learning.CollectionAdminMapper;
import com.apexcode.system.service.learning.CollectionAdminService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CollectionAdminTest {
    private final CollectionAdminMapper mapper = mock(CollectionAdminMapper.class);
    private final TokenService tokens = mock(TokenService.class);
    private final CollectionAdminService service = new CollectionAdminService(mapper, tokens);

    @Test
    void requiresAdminBeforeAccessingDrafts() {
        when(tokens.requireUser(UserIdentity.ADMIN)).thenThrow(ServiceException.class);
        assertThrows(ServiceException.class, () -> service.detail(3L));
        assertThrows(ServiceException.class, () -> service.publish(3L, 1));
        verifyNoInteractions(mapper);
    }

    @Test
    void rejectsDuplicateOrMissingQuestionsBeforeChangingCollection() {
        when(tokens.requireUser(UserIdentity.ADMIN)).thenReturn(1L);
        var draft = new LearningCollectionDTO();
        draft.setTitle("动态规划");
        draft.setQuestionIds(List.of(8L, 8L));
        assertThrows(ServiceException.class, () -> service.create(draft));
        verifyNoInteractions(mapper);
        draft.setQuestionIds(List.of(8L, 5L));
        when(mapper.lockQuestions(draft.getQuestionIds())).thenReturn(List.of(5L));
        assertThrows(ServiceException.class, () -> service.create(draft));
        verify(mapper, never()).create(anyLong(), any(), anyLong());
    }

    @Test
    void emptyDraftCannotBePublished() {
        when(tokens.requireUser(UserIdentity.ADMIN)).thenReturn(1L);
        when(mapper.lockStatus(3L)).thenReturn(0);
        when(mapper.questionIds(3L)).thenReturn(List.of());
        assertThrows(ServiceException.class, () -> service.publish(3L, 1));
        verify(mapper, never()).publish(anyLong(), anyInt());
    }

    @Test
    void sessionIdentityCannotBeSubstitutedByUserId() {
        var session = new LoginUser();
        var auth = new TokenService() {
            @Override
            public LoginUser getLoginUserByKey(String key) {
                return session;
            }
        };
        try {
            ThreadLocalUtil.set(Constants.USER_ID, 1L);
            assertThrows(ServiceException.class, () -> auth.requireUser(UserIdentity.ADMIN));
            ThreadLocalUtil.set(Constants.USER_KEY, "test");
            session.setIdentity(UserIdentity.ORDINARY.getValue());
            assertThrows(ServiceException.class, () -> auth.requireUser(UserIdentity.ADMIN));
            assertEquals(1L, auth.requireUser(UserIdentity.ORDINARY));
            session.setIdentity(UserIdentity.ADMIN.getValue());
            assertThrows(ServiceException.class, () -> auth.requireUser(UserIdentity.ORDINARY));
            assertEquals(1L, auth.requireUser(UserIdentity.ADMIN));
        } finally {
            ThreadLocalUtil.remove();
        }
    }
}
