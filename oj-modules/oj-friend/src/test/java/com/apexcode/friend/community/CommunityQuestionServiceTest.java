package com.apexcode.friend.community;

import com.apexcode.common.core.community.CommunityVocabulary.QuestionStatus;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.friend.community.access.CommunityAccess;
import com.apexcode.friend.community.question.mapper.CommunityQuestionMapper;
import com.apexcode.friend.community.question.model.CommunityQuestionModels.AskRequest;
import com.apexcode.friend.community.question.model.CommunityQuestionModels.ClarificationView;
import com.apexcode.friend.community.question.service.CommunityQuestionService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CommunityQuestionServiceTest {
    private final CommunityQuestionMapper questions = mock(CommunityQuestionMapper.class);
    private final CommunityAccess access = mock(CommunityAccess.class);
    private final CommunityQuestionService service = new CommunityQuestionService(questions, access);

    @Test
    void nonParticipantCannotSubmitDuringLiveContest() {
        when(access.writer()).thenReturn(42L);
        var request = new AskRequest();
        request.setContent("裁判，这道题的输入格式如何理解？");

        assertThrows(ServiceException.class, () -> service.ask(9, request));
        verify(questions).askDuringContest(anyLong(), eq(9L), eq(42L), anyString(), eq(1), eq(QuestionStatus.OPEN));
    }

    @Test
    void onlyParticipantsCanReadClarificationsBeforeContestEnd() {
        when(access.reader()).thenReturn(42L);
        when(questions.canRead(9L, 42L, 1)).thenReturn(false);
        assertThrows(ServiceException.class, () -> service.clarifications(9, 1, 20));
        verify(questions, never()).listClarifications(anyLong(), anyInt(), anyLong(), anyInt());
    }

    @Test
    void afterContestEndsPublicProjectionContainsOnlyModeratorAuthoredClarification() {
        when(access.reader()).thenReturn(42L);
        when(questions.canRead(9L, 42L, 1)).thenReturn(true);
        var publicAnswer = new ClarificationView();
        publicAnswer.setContent("所有提交按题目陈述中的格式读取输入。");
        when(questions.listClarifications(9L, 1, 0, 20)).thenReturn(List.of(publicAnswer));
        when(questions.countClarifications(9L, 1)).thenReturn(1L);

        var page = service.clarifications(9, 1, 20);
        var row = (ClarificationView) page.getRows().getFirst();
        assertEquals(1, page.getTotal());
        assertEquals("所有提交按题目陈述中的格式读取输入。", row.getContent());
        assertFalse(java.util.Arrays.stream(row.getClass().getDeclaredFields())
                .anyMatch(field -> field.getName().contains("question") || field.getName().contains("asker")));
    }
}
