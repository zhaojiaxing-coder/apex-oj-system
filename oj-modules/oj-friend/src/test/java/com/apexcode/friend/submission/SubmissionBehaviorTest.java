package com.apexcode.friend.submission;

import com.apexcode.api.RemoteJudgeService;
import com.apexcode.api.domain.dto.JudgeSubmitDTO;
import com.apexcode.common.core.constants.Constants;
import com.apexcode.common.core.utils.ThreadLocalUtil;
import com.apexcode.friend.question.mapper.QuestionMapper;
import com.apexcode.friend.question.model.Question;
import com.apexcode.friend.submission.dispatch.JudgeTaskPublisher;
import com.apexcode.friend.submission.mapper.SubmissionMapper;
import com.apexcode.friend.submission.model.SubmissionRequests.SubmissionHistoryQuery;
import com.apexcode.friend.submission.model.SubmissionRequests.SubmitCodeRequest;
import com.apexcode.friend.submission.service.SubmissionQueryService;
import com.apexcode.friend.submission.service.SubmissionRateLimiter;
import com.apexcode.friend.submission.service.SubmissionService;
import com.github.pagehelper.PageHelper;
import org.junit.jupiter.api.*;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SubmissionBehaviorTest {
    private final QuestionMapper questions = mock(QuestionMapper.class);
    private final SubmissionMapper history = mock(SubmissionMapper.class);
    private final SubmissionRateLimiter guard = mock(SubmissionRateLimiter.class);
    private final JudgeTaskPublisher queue = mock(JudgeTaskPublisher.class);
    private final RemoteJudgeService remote = mock(RemoteJudgeService.class);
    private final SubmissionService service = new SubmissionService(questions, remote, queue, history, guard);
    private final SubmitCodeRequest dto = new SubmitCodeRequest();

    @BeforeEach void prepare() {
        ThreadLocalUtil.set(Constants.USER_ID, 7L);
        var q = new Question();
        q.setQuestionId(3L);
        q.setMainFuc("main");
        q.setQuestionCase("[{input:1,output:2}]");
        q.setDifficulty(1);
        q.setTimeLimit(100L);
        q.setSpaceLimit(1024L);
        when(questions.selectById(3L)).thenReturn(q);
        dto.setQuestionId(3L);
        dto.setProgramType(0);
        dto.setUserCode("class Solution {}");
    }

    @AfterEach void clear() { ThreadLocalUtil.remove(); }

    @Test void asynchronousSubmissionUsesOneIdAndWritesBeforeSending() {
        Long id = service.submitAsync(dto);
        var request = ArgumentCaptor.forClass(JudgeSubmitDTO.class);
        var order = inOrder(guard, history, queue);
        order.verify(guard).check(request.capture());
        order.verify(history).insertSubmission(same(request.getValue()));
        order.verify(queue).publish(same(request.getValue()));
        assertEquals(id, request.getValue().getSubmitId());
        assertEquals("class Solution {\nmain\n}", request.getValue().getUserCode());
    }

    @Test void absentSynchronousResultMarksHistoryAndPreservesReturnValue() {
        assertNull(service.submit(dto));
        var request = ArgumentCaptor.forClass(JudgeSubmitDTO.class);
        var order = inOrder(guard, history, remote);
        order.verify(guard).check(request.capture());
        order.verify(history).insertSubmission(same(request.getValue()));
        order.verify(remote).doJudgeJavaCode(same(request.getValue()));
        order.verify(history).failSubmission(request.getValue().getSubmitId(), "同步判题服务未返回结果");
    }

    @Test void deliveryFailureClosesTheSameHistoryRowAndRethrows() {
        var failure = new IllegalStateException("queue unavailable");
        doThrow(failure).when(queue).publish(any());
        assertSame(failure, assertThrows(IllegalStateException.class, () -> service.submitAsync(dto)));
        var request = ArgumentCaptor.forClass(JudgeSubmitDTO.class);
        verify(history).insertSubmission(request.capture());
        verify(history).failSubmission(request.getValue().getSubmitId(), "异步判题任务投递失败");
    }

    // 历史 SQL 将 INVALID 解释为空结果，不能让错误筛选条件退化成全量查询。
    @Test void historyNormalizesRecognizedStatusesAndRejectsUnknownOnes() {
        var service = new SubmissionQueryService(history);
        var query = new SubmissionHistoryQuery();
        try {
            query.setStatus(" accepted ");
            service.submissionHistory(query);
            assertEquals("ACCEPTED", query.getStatus());
            query.setStatus("unknown");
            service.submissionHistory(query);
            assertEquals("INVALID", query.getStatus());
            service.submissionHistory(null);
            verify(history).selectSubmissionHistory(eq(7L), argThat(q -> q.getStatus() == null
                    && q.safePageNum() == 1 && q.safePageSize() == 20));
        } finally {
            PageHelper.clearPage();
        }
    }
}
