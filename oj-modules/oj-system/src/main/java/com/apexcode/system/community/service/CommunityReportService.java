package com.apexcode.system.community.service;

import com.apexcode.common.core.community.CommunityVocabulary.ModerationAction;
import com.apexcode.common.core.community.CommunityVocabulary.ModerationTarget;
import com.apexcode.common.core.community.CommunityVocabulary.ReportDecision;
import com.apexcode.common.core.community.CommunityVocabulary.ReportStatus;
import com.apexcode.common.core.community.CommunityVocabulary.TargetType;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.core.enums.UserIdentity;
import com.apexcode.common.mybatis.message.InboxNotificationService;
import com.apexcode.common.security.community.CommunityInput;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.common.security.service.TokenService;
import com.apexcode.system.community.mapper.CommunityAuditMapper;
import com.apexcode.system.community.mapper.CommunityReportMapper;
import com.apexcode.system.community.model.CommunityModerationModels.ReportView;
import com.apexcode.system.community.model.CommunityModerationModels.ResolveReportRequest;
import com.apexcode.system.community.model.CommunityModerationRecords.ReportRecord;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CommunityReportService {
    private static final String NOTIFICATION_TITLE = "社区举报处理结果";

    private final CommunityReportMapper reports;
    private final CommunityAuditMapper audit;
    private final CommunityContentModerationService contentModeration;
    private final TokenService tokens;
    private final InboxNotificationService notifications;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public TableDataInfo listPending(int pageNum, int pageSize) {
        tokens.requireUser(UserIdentity.ADMIN);
        int page = CommunityInput.pageNumber(pageNum);
        int size = CommunityInput.pageSize(pageSize);
        String pending = ReportStatus.PENDING.name();
        List<ReportView> rows = reports.listPending(TargetType.POST.name(), TargetType.COMMENT.name(),
                pending, CommunityInput.pageOffset(page, size), size);
        return TableDataInfo.success(rows, reports.countPending(pending));
    }

    @Transactional
    public void resolve(long reportId, ResolveReportRequest request) {
        if (reportId <= 0) throw CommunityInput.invalid();
        long operatorId = tokens.requireUser(UserIdentity.ADMIN);
        if (request == null || request.getDecision() == null || request.getAction() == null) {
            throw CommunityInput.invalid();
        }
        String reason = CommunityInput.requiredText(request.getReason(), CommunityInput.MAX_REASON_LENGTH);
        ReportRecord report = reports.lock(reportId);
        if (report == null || !ReportStatus.PENDING.name().equals(report.getStatus())) throw missing();
        boolean accepted = request.getDecision() == ReportDecision.RESOLVE;
        ModerationAction action = request.getAction();
        if (action != ModerationAction.NO_ACTION) {
            boolean lockPost = action == ModerationAction.LOCK && TargetType.POST.name().equals(report.getTargetType());
            if (!accepted || !(action == ModerationAction.HIDE || lockPost)) throw CommunityInput.invalid();
            contentModeration.applyReportAction(report, action, operatorId, reason);
        }
        String nextStatus = accepted ? ReportStatus.RESOLVED.name() : ReportStatus.REJECTED.name();
        if (reports.resolve(reportId, nextStatus, reason, operatorId, ReportStatus.PENDING.name()) != 1) {
            throw missing();
        }
        recordDecision(operatorId, reportId, reason, accepted);
        notifications.notifyUser(operatorId, report.getReporterId(), NOTIFICATION_TITLE,
                "你的举报 #" + reportId + (accepted ? " 已受理并结案。" : " 已驳回。"));
    }

    private void recordDecision(long operatorId, long reportId, String reason, boolean accepted) {
        var decision = accepted ? ModerationAction.RESOLVE_REPORT : ModerationAction.REJECT_REPORT;
        if (audit.insert(IdWorker.getId(), operatorId, decision.name(),
                ModerationTarget.REPORT.name(), reportId, reportId, reason) != 1) {
            throw new IllegalStateException("举报裁决审计记录写入失败");
        }
    }

    private static ServiceException missing() {
        return new ServiceException(ResultCode.FAILED_NOT_EXISTS);
    }

}
