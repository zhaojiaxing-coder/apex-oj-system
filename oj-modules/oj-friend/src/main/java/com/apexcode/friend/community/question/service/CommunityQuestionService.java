package com.apexcode.friend.community.question.service;

import com.apexcode.common.core.community.CommunityVocabulary.QuestionStatus;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.common.core.enums.PublicationStatus;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.security.community.CommunityInput;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.friend.community.access.CommunityAccess;
import com.apexcode.friend.community.question.mapper.CommunityQuestionMapper;
import com.apexcode.friend.community.question.model.CommunityQuestionModels.AskRequest;
import com.apexcode.friend.community.question.model.CommunityQuestionModels.ClarificationView;
import com.apexcode.friend.community.question.model.CommunityQuestionModels.OwnQuestionView;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CommunityQuestionService {
    private final CommunityQuestionMapper mapper;
    private final CommunityAccess access;

    @Transactional
    public long ask(long examId, AskRequest request) {
        requireId(examId);
        long userId = access.writer();

        if (request == null) throw CommunityInput.invalid();
        String content = CommunityInput.requiredText(request.getContent(), CommunityInput.MAX_QUESTION_CONTENT);
        long questionId = IdWorker.getId();
        if (mapper.askDuringContest(questionId, examId, userId, content,
                PublicationStatus.PUBLISHED.code(), QuestionStatus.OPEN) != 1) throw missing();
        return questionId;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public TableDataInfo ownQuestions(long examId, int pageNum, int pageSize) {
        requireId(examId);
        long userId = access.reader();
        requireReadWindow(examId, userId);
        int page = CommunityInput.pageNumber(pageNum);
        int size = CommunityInput.pageSize(pageSize);
        List<OwnQuestionView> rows = mapper.listOwn(examId, userId, CommunityInput.pageOffset(page, size), size);
        return TableDataInfo.success(rows, mapper.countOwn(examId, userId));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public TableDataInfo clarifications(long examId, int pageNum, int pageSize) {
        requireId(examId);
        long userId = access.reader();
        requireReadWindow(examId, userId);
        int page = CommunityInput.pageNumber(pageNum);
        int size = CommunityInput.pageSize(pageSize);
        List<ClarificationView> rows = mapper.listClarifications(examId, PublicationStatus.PUBLISHED.code(),
                CommunityInput.pageOffset(page, size), size);
        return TableDataInfo.success(rows, mapper.countClarifications(examId, PublicationStatus.PUBLISHED.code()));
    }

    private void requireReadWindow(long examId, long userId) {
        if (!mapper.canRead(examId, userId, PublicationStatus.PUBLISHED.code())) throw missing();
    }

    private static void requireId(long id) {
        if (id <= 0) throw CommunityInput.invalid();
    }

    private static ServiceException missing() {
        return new ServiceException(ResultCode.FAILED_NOT_EXISTS);
    }
}
