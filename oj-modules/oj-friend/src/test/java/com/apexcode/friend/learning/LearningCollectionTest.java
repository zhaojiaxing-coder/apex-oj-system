package com.apexcode.friend.learning;

import com.apexcode.common.core.enums.UserIdentity;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.common.security.service.TokenService;
import com.apexcode.friend.domain.learning.CollectionView;
import com.apexcode.friend.domain.learning.LearningProgressDTO;

import java.time.LocalDateTime;
import java.util.List;
import com.apexcode.friend.mapper.learning.LearningCollectionMapper;
import com.apexcode.friend.service.learning.impl.LearningCollectionService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LearningCollectionTest {
    private final LearningCollectionMapper mapper = mock(LearningCollectionMapper.class);
    private final TokenService tokens = mock(TokenService.class);
    private final LearningCollectionService service = new LearningCollectionService(mapper, tokens);

    @Test
    void progressRequiresPublishedCollectionMembershipAndCurrentItem() {
        when(tokens.requireUser(UserIdentity.ORDINARY)).thenReturn(7L);
        var change = new LearningProgressDTO();
        change.setCollectionId(4L);
        change.setQuestionId(6L);
        change.setStatus(2);
        when(mapper.lockStatus(4L)).thenReturn(0, 1);
        assertThrows(ServiceException.class, () -> service.setProgress(change));
        assertThrows(ServiceException.class, () -> service.setProgress(change));
        when(mapper.lockMembership(7L, 4L)).thenReturn(7L);
        assertThrows(ServiceException.class, () -> service.setProgress(change));
        verify(mapper, never()).setProgress(anyLong(), any());
        when(mapper.hasItem(4L, 6L)).thenReturn(true);
        service.setProgress(change);
        verify(mapper).setProgress(7L, change);
    }

    @Test
    void cannotReadAnotherUsersProgressOrJoinUnpublishedCollection() {
        when(tokens.requireUser(UserIdentity.ORDINARY)).thenReturn(7L);
        when(mapper.lockStatus(4L)).thenReturn(0);
        assertThrows(ServiceException.class, () -> service.join(4L));
        assertThrows(ServiceException.class, () -> service.progress(4L));
        verify(mapper, never()).join(anyLong(), anyLong());
        verify(mapper, never()).items(anyLong(), anyLong());
    }

    @Test
    void resumeUsesManualOrderAndOnlyCountsCompletedItems() {
        var view = new CollectionView();
        view.setJoinTime(LocalDateTime.now());
        view.setPublishStatus(1);
        assertEquals(0, view.getProgressPercent());
        var first = new CollectionView.Item();
        first.setQuestionId("9");
        first.setStatus(2);
        var next = new CollectionView.Item();
        next.setQuestionId("7");
        next.setStatus(1);
        var last = new CollectionView.Item();
        last.setQuestionId("5");
        view.setItems(List.of(first, next, last));
        view.setQuestionCount(3);
        view.setCompletedCount(1);
        view.setInProgressCount(1);
        assertEquals(33, view.getProgressPercent());
        assertEquals(1, view.getNotStartedCount());
        assertEquals("7", view.getNextQuestionId());
        view.setPublishStatus(0);
        assertNull(view.getNextQuestionId());
    }
}
