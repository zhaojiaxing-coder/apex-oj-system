package com.apexcode.system.community;

import com.apexcode.common.core.community.CommunityVocabulary.*;
import com.apexcode.common.core.enums.UserIdentity;
import com.apexcode.common.mybatis.message.InboxNotificationService;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.common.security.service.TokenService;
import com.apexcode.system.community.mapper.*;
import com.apexcode.system.community.model.CommunityModerationModels.*;
import com.apexcode.system.community.model.CommunityModerationRecords.*;
import com.apexcode.system.community.service.*;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

// COMMUNITY_DESIGN 验收矩阵要求已裁决举报、已答问题不可重复操作或投递。
class CommunityDecisionTest {
    private final CommunityAuditMapper audit = mock(CommunityAuditMapper.class);
    private final TokenService tokens = mock(TokenService.class);
    private final InboxNotificationService inbox = mock(InboxNotificationService.class);

    @Test
    void closedReportDoesNotTriggerAnotherAction() {
        when(tokens.requireUser(UserIdentity.ADMIN)).thenReturn(12L);
        var reports = mock(CommunityReportMapper.class);
        var content = mock(CommunityContentModerationService.class);
        var service = new CommunityReportService(reports, audit, content, tokens, inbox);
        var report = new ReportRecord();
        report.setStatus(ReportStatus.RESOLVED.name());
        when(reports.lock(42)).thenReturn(report);
        var request = new ResolveReportRequest();
        request.setAction(ModerationAction.HIDE);
        request.setDecision(ReportDecision.RESOLVE);
        request.setReason("广告");
        assertThrows(ServiceException.class, () -> service.resolve(42, request));
        verifyNoInteractions(content, inbox, audit);
    }

    @Test
    void reportCannotBeUsedToPromoteReportedContent() {
        when(tokens.requireUser(UserIdentity.ADMIN)).thenReturn(12L);
        var reports = mock(CommunityReportMapper.class);
        var content = mock(CommunityContentModerationService.class);
        var service = new CommunityReportService(reports, audit, content, tokens, inbox);
        var report = new ReportRecord();
        report.setStatus(ReportStatus.PENDING.name());
        report.setTargetType(TargetType.POST.name());
        when(reports.lock(42)).thenReturn(report);
        var request = new ResolveReportRequest();
        request.setAction(ModerationAction.FEATURE);
        request.setDecision(ReportDecision.RESOLVE);
        request.setReason("不应通过举报入口加精");
        assertThrows(ServiceException.class, () -> service.resolve(42, request));
        verifyNoInteractions(content, inbox, audit);
    }

    @Test
    void concurrentAnswerLosingTheConditionalUpdateCannotSendOrLog() {
        when(tokens.requireUser(UserIdentity.ADMIN)).thenReturn(12L);
        var questions = mock(CommunityQuestionAdminMapper.class);
        var service = new CommunityQuestionAdminService(questions, audit, tokens, inbox);
        var question = new QuestionRecord();
        question.setStatus(QuestionStatus.OPEN.name());
        when(questions.lock(7)).thenReturn(question);
        var answer = new AnswerRequest();
        answer.setPrivateAnswer("仅选手可见");
        answer.setReason("解释赛制");
        assertThrows(ServiceException.class, () -> service.answer(7, answer));
        verify(questions).answer(7, "仅选手可见", null, "ANSWERED", 12, "OPEN");
        verifyNoInteractions(inbox, audit);
    }
}
