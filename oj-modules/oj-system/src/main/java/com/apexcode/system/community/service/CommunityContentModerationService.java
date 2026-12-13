package com.apexcode.system.community.service;

import com.apexcode.common.core.community.CommunityVocabulary.CommentStatus;
import com.apexcode.common.core.community.CommunityVocabulary.ModerationAction;
import com.apexcode.common.core.community.CommunityVocabulary.ModerationTarget;
import com.apexcode.common.core.community.CommunityVocabulary.PostStatus;
import com.apexcode.common.core.community.CommunityVocabulary.TargetType;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.core.enums.UserIdentity;
import com.apexcode.common.mybatis.message.InboxNotificationService;
import com.apexcode.common.security.community.CommunityInput;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.common.security.service.TokenService;
import com.apexcode.system.community.mapper.CommunityAuditMapper;
import com.apexcode.system.community.mapper.CommunityContentModerationMapper;
import com.apexcode.system.community.model.CommunityModerationModels.ContentActionRequest;
import com.apexcode.system.community.model.CommunityModerationRecords.CommentRecord;
import com.apexcode.system.community.model.CommunityModerationRecords.PostRecord;
import com.apexcode.system.community.model.CommunityModerationRecords.ReportRecord;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CommunityContentModerationService {
    private static final String NOTIFICATION_TITLE = "社区内容审核通知";

    private final CommunityContentModerationMapper contentMapper;
    private final CommunityAuditMapper auditMapper;
    private final TokenService tokens;
    private final InboxNotificationService notifications;

    @Transactional
    public void moderatePost(long postId, ContentActionRequest request) {
        moderate(TargetType.POST, postId, request);
    }

    @Transactional
    public void moderateComment(long commentId, ContentActionRequest request) {
        moderate(TargetType.COMMENT, commentId, request);
    }

    private void moderate(TargetType target, long id, ContentActionRequest request) {
        long operator = tokens.requireUser(UserIdentity.ADMIN);
        CommunityInput.requirePositiveId(id);
        if (request == null || request.getAction() == null) throw CommunityInput.invalid();
        String reason = CommunityInput.requiredText(request.getReason(), CommunityInput.MAX_REASON_LENGTH);
        apply(target, id, request.getAction(), operator, null, reason);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void applyReportAction(ReportRecord report, ModerationAction action, long operator, String reason) {
        TargetType target = CommunityInput.enumValue(report.getTargetType(), TargetType::valueOf);
        apply(target, report.getTargetId(), action, operator, report.getReportId(), reason);
    }

    private void apply(TargetType target, long id, ModerationAction action, long operator, Long reportId, String reason) {
        long authorId = switch (target) {
            case POST -> {
                PostRecord post = contentMapper.lockPost(id);
                if (post == null) throw missing();
                applyPostAction(post, action);
                yield post.getAuthorId();
            }
            case COMMENT -> {
                CommentRecord comment = contentMapper.lockComment(id);
                if (comment == null) throw missing();
                applyCommentAction(comment, action);
                yield comment.getAuthorId();
            }
        };
        recordLog(operator, action, ModerationTarget.valueOf(target.name()), id, reportId, reason);
        String subject = target == TargetType.POST ? "帖子" : "评论";
        notifications.notifyUser(operator, authorId, NOTIFICATION_TITLE,
                "你的" + subject + " #" + id + " 已" + action.getLabel() + "。");
    }

    private void applyCommentAction(CommentRecord comment, ModerationAction action) {
        String expected;
        String next;
        if (action == ModerationAction.HIDE) {
            expected = CommentStatus.VISIBLE.name();
            next = CommentStatus.HIDDEN.name();
        } else if (action == ModerationAction.RESTORE) {
            expected = CommentStatus.HIDDEN.name();
            next = CommentStatus.VISIBLE.name();
        } else {
            throw CommunityInput.invalid();
        }
        requireExpectedStatus(comment.getStatus(), expected);
        if (contentMapper.updateComment(comment.getCommentId(), next, expected) != 1) throw missing();
    }

    private void applyPostAction(PostRecord post, ModerationAction action) {
        PostStatus status = CommunityInput.enumValue(post.getStatus(), PostStatus::valueOf);
        String nextStatus = status.name();
        boolean locked = post.isLocked();
        boolean pinned = post.isPinned();
        boolean featured = post.isFeatured();
        requireExpectedStatus(status.name(), action == ModerationAction.RESTORE
                ? PostStatus.HIDDEN.name() : PostStatus.VISIBLE.name());
        switch (action) {
            case HIDE -> nextStatus = PostStatus.HIDDEN.name();
            case RESTORE -> nextStatus = PostStatus.VISIBLE.name();
            case LOCK, UNLOCK -> locked = changeFlag(locked, action == ModerationAction.LOCK);
            case PIN, UNPIN -> pinned = changeFlag(pinned, action == ModerationAction.PIN);
            case FEATURE, UNFEATURE -> featured = changeFlag(featured, action == ModerationAction.FEATURE);
            default -> throw CommunityInput.invalid();
        }
        if (contentMapper.updatePost(post.getPostId(), nextStatus, locked, pinned, featured, status.name()) != 1) {
            throw missing();
        }
    }

    private static boolean changeFlag(boolean current, boolean requested) {
        if (current == requested) throw new ServiceException(ResultCode.FAILED_COMMUNITY_STATE);
        return requested;
    }

    private void recordLog(long operatorId, ModerationAction action, ModerationTarget targetType,
                           long targetId, Long reportId, String reason) {
        if (auditMapper.insert(IdWorker.getId(), operatorId, action.name(), targetType.name(),
                targetId, reportId, reason) != 1) throw new IllegalStateException("社区治理审计记录写入失败");
    }

    private static void requireExpectedStatus(String actual, String expected) {
        if (!expected.equals(actual)) throw new ServiceException(ResultCode.FAILED_COMMUNITY_STATE);
    }

    private static ServiceException missing() {
        return new ServiceException(ResultCode.FAILED_NOT_EXISTS);
    }
}
