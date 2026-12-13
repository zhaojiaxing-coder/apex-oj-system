package com.apexcode.friend.community.interaction.service;

import com.apexcode.common.core.community.CommunityVocabulary.CommentStatus;
import com.apexcode.common.core.community.CommunityVocabulary.ReportStatus;
import com.apexcode.common.core.community.CommunityVocabulary.TargetType;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.mybatis.message.InboxNotificationService;
import com.apexcode.common.security.community.CommunityInput;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.friend.community.access.CommunityAccess;
import com.apexcode.friend.community.comment.mapper.CommunityCommentMapper.ReportTarget;
import com.apexcode.friend.community.comment.mapper.CommunityCommentMapper;
import com.apexcode.friend.community.interaction.mapper.CommunityInteractionMapper;
import com.apexcode.friend.community.interaction.model.CommunityInteractionModels.ReportRequest;
import com.apexcode.friend.community.post.model.CommunityPostModels.Detail;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CommunityInteractionService {
    private static final String LIKE_NOTIFICATION_TITLE = "竞赛社区收到点赞";

    private final CommunityInteractionMapper interactions;
    private final CommunityCommentMapper comments;
    private final CommunityAccess access;
    private final InboxNotificationService notifications;

    @Transactional
    public void like(long postId, Boolean active) {
        toggle(postId, active, interactions::like, interactions::unlike, true);
    }

    @Transactional
    public void favorite(long postId, Boolean active) {
        toggle(postId, active, interactions::favorite, interactions::unfavorite, false);
    }

    @Transactional
    public void subscribe(long postId, Boolean active) {
        toggle(postId, active, interactions::subscribe, interactions::unsubscribe, false);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public TableDataInfo myReports(int pageNum, int pageSize) {
        long reporterId = access.reader();
        int size = CommunityInput.pageSize(pageSize);
        var rows = interactions.listOwnReports(reporterId, CommunityInput.pageOffset(pageNum, size), size);
        return TableDataInfo.success(rows, interactions.countOwnReports(reporterId));
    }

    @Transactional
    public long report(ReportRequest request) {
        long userId = access.writer();
        if (request == null || request.getTargetType() == null || request.getReason() == null) {
            throw CommunityInput.invalid();
        }
        CommunityInput.requirePositiveId(request.getTargetId());
        String description = CommunityInput.optionalText(request.getDescription(), CommunityInput.MAX_REASON_LENGTH);
        long targetAuthorId;
        if (request.getTargetType() == TargetType.POST) {
            Detail post = access.visibleForUpdate(request.getTargetId());
            targetAuthorId = post.getAuthorId();
        } else {
            ReportTarget target = comments.selectReportTarget(request.getTargetId(), CommentStatus.VISIBLE.name());
            if (target == null) throw missing();
            access.visibleForUpdate(target.postId());
            if (comments.lockVisibleParent(request.getTargetId(), target.postId(), CommentStatus.VISIBLE.name()) == null) {
                throw missing();
            }
            targetAuthorId = target.authorId();
        }
        if (targetAuthorId == userId) throw CommunityInput.invalid();
        if (interactions.selectExistingReport(userId, request.getTargetType().name(), request.getTargetId()) != null) {
            throw new ServiceException(ResultCode.FAILED_ALREADY_EXISTS);
        }
        long reportId = IdWorker.getId();
        if (interactions.insertReport(reportId, userId, request.getTargetType().name(), request.getTargetId(),
                request.getReason().name(), description, ReportStatus.PENDING.name()) != 1) {
            throw new IllegalStateException("举报记录写入不完整");
        }
        return reportId;
    }

    private void toggle(long postId, Boolean active, ToggleAction enable, ToggleAction disable, boolean notifyOnEnable) {
        if (active == null || postId <= 0) throw CommunityInput.invalid();
        long userId = access.writer();
        Detail post = active ? access.openForDiscussion(postId) : access.visibleForUpdate(postId);
        int changed = (active ? enable : disable).apply(postId, userId);
        if (active && changed == 1 && notifyOnEnable && post.getAuthorId() != userId) {
            notifications.notifyUser(userId, post.getAuthorId(), LIKE_NOTIFICATION_TITLE, "你的帖子 #" + postId + " 收到了新的点赞。");
        }
    }

    private static ServiceException missing() {
        return new ServiceException(ResultCode.FAILED_NOT_EXISTS);
    }

    @FunctionalInterface
    private interface ToggleAction {
        int apply(long postId, long userId);
    }
}
