package com.apexcode.system.community.service;

import com.apexcode.common.core.community.CommunityVocabulary.ModerationAction;
import com.apexcode.common.core.community.CommunityVocabulary.ModerationTarget;
import com.apexcode.common.core.community.CommunityVocabulary.QuestionStatus;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.core.enums.UserIdentity;
import com.apexcode.common.mybatis.message.InboxNotificationService;
import com.apexcode.common.security.community.CommunityInput;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.common.security.service.TokenService;
import com.apexcode.system.community.mapper.CommunityAuditMapper;
import com.apexcode.system.community.mapper.CommunityQuestionAdminMapper;
import com.apexcode.system.community.model.CommunityModerationModels.AnswerRequest;
import com.apexcode.system.community.model.CommunityModerationModels.PageQuery;
import com.apexcode.system.community.model.CommunityModerationModels.QuestionView;
import com.apexcode.system.community.model.CommunityModerationRecords.QuestionRecord;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CommunityQuestionAdminService {
    private static final String NOTIFICATION_TITLE = "竞赛提问收到答复";

    private final CommunityQuestionAdminMapper mapper;
    private final CommunityAuditMapper auditMapper;
    private final TokenService tokens;
    private final InboxNotificationService notifications;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public TableDataInfo list(PageQuery query) {
        tokens.requireUser(UserIdentity.ADMIN);
        PageQuery filter = query == null ? new PageQuery() : query;
        QuestionStatus status = filter.getStatus() == null ? QuestionStatus.OPEN : filter.getStatus();
        if (filter.getExamId() != null) CommunityInput.requirePositiveId(filter.getExamId());
        int page = CommunityInput.pageNumber(filter.getPageNum());
        int size = CommunityInput.pageSize(filter.getPageSize());
        List<QuestionView> questions = mapper.list(filter.getExamId(), status.name(), CommunityInput.pageOffset(page, size), size);
        return TableDataInfo.success(questions, mapper.count(filter.getExamId(), status.name()));
    }

    @Transactional
    public void answer(long questionId, AnswerRequest request) {
        if (questionId <= 0) throw CommunityInput.invalid();
        long operatorId = tokens.requireUser(UserIdentity.ADMIN);
        if (request == null) throw CommunityInput.invalid();
        String privateAnswer = CommunityInput.optionalText(request.getPrivateAnswer(), CommunityInput.MAX_QUESTION_CONTENT);
        String clarification = CommunityInput.optionalText(request.getPublicClarification(),
                CommunityInput.MAX_QUESTION_CONTENT);
        if (privateAnswer == null && clarification == null) throw CommunityInput.invalid();
        String reason = CommunityInput.requiredText(request.getReason(), CommunityInput.MAX_REASON_LENGTH);
        QuestionRecord question = mapper.lock(questionId);
        if (question == null || !QuestionStatus.OPEN.name().equals(question.getStatus())) throw missing();
        int changed = mapper.answer(questionId, privateAnswer, clarification,
                QuestionStatus.ANSWERED.name(), operatorId, QuestionStatus.OPEN.name());
        if (changed != 1) throw missing();
        recordLog(operatorId, questionId, reason);
        notifications.notifyUser(operatorId, question.getAskerId(), NOTIFICATION_TITLE,
                "竞赛 #" + question.getExamId() + " 的提问 #" + questionId + " 已答复，请在我的提问中查看。");
    }

    private void recordLog(long operatorId, long questionId, String reason) {
        if (auditMapper.insert(IdWorker.getId(), operatorId, ModerationAction.ANSWER_QUESTION.name(),
                ModerationTarget.QUESTION.name(), questionId, null, reason) != 1) {
            throw new IllegalStateException("裁判答疑审计记录写入失败");
        }
    }

    private static ServiceException missing() {
        return new ServiceException(ResultCode.FAILED_NOT_EXISTS);
    }
}
