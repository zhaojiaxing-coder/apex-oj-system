package com.apexcode.system.exam;

import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.system.exam.cache.ExamCacheManager;
import com.apexcode.system.exam.mapper.ExamMapper;
import com.apexcode.system.exam.mapper.ExamQuestionMapper;
import com.apexcode.system.exam.model.Exam;
import com.apexcode.system.exam.service.ExamAdminService;
import com.apexcode.system.question.mapper.QuestionMapper;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExamAdminBehaviorTest {
    private final ExamMapper exams = mock(ExamMapper.class);
    private final ExamQuestionMapper items = mock(ExamQuestionMapper.class);
    private final ExamCacheManager cache = mock(ExamCacheManager.class);
    private final ExamAdminService service = new ExamAdminService(exams, mock(QuestionMapper.class), items, cache);

    // 原竞赛服务对题目操作优先检查开赛时间，对删除竞赛优先检查发布状态。
    @Test void alreadyPublishedAndStartedKeepsOperationSpecificErrorOrder() {
        var exam = new Exam();
        exam.setStatus(1);
        exam.setStartTime(LocalDateTime.of(2000, 1, 1, 0, 0));
        when(exams.selectById(7L)).thenReturn(exam);
        var question = assertThrows(ServiceException.class, () -> service.questionDelete(7L, 2L));
        var contest = assertThrows(ServiceException.class, () -> service.delete(7L));
        assertEquals(ResultCode.EXAM_STARTED, question.getResultCode());
        assertEquals(ResultCode.EXAM_IS_PUBLISH, contest.getResultCode());
        verifyNoInteractions(items, cache);
    }
}
