package com.apexcode.friend.community.comment.service;

import com.apexcode.common.core.community.CommunityVocabulary.CommentStatus;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.common.core.enums.PublicationStatus;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.mybatis.message.InboxNotificationService;
import com.apexcode.common.security.community.CommunityInput;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.friend.community.access.CommunityAccess;
import com.apexcode.friend.community.comment.mapper.CommunityCommentMapper;
import com.apexcode.friend.community.comment.model.CommunityCommentModels.CommentView;
import com.apexcode.friend.community.comment.model.CommunityCommentModels.CreateRequest;
import com.apexcode.friend.community.post.mapper.CommunityPostMapper;
import com.apexcode.friend.community.post.model.CommunityPostModels.Detail;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CommunityCommentService {
    private static final String NOTIFICATION_TITLE = "社区收到新评论";
    private static final String REPLY_TITLE = "社区收到新回复";

    private final CommunityCommentMapper comments;
    private final CommunityPostMapper posts;
    private final CommunityAccess access;
    private final InboxNotificationService notifications;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public TableDataInfo list(long postId, Long parentId, int pageNum, int pageSize) {
        requireId(postId);
        if (parentId != null) CommunityInput.requirePositiveId(parentId);
        access.reader();
        if (posts.visibleId(postId, PublicationStatus.PUBLISHED.code()) == null) throw missing();
        requireParentInThread(postId, parentId);
        int page = CommunityInput.pageNumber(pageNum);
        int size = CommunityInput.pageSize(pageSize);
        List<CommentView> rows = comments.list(postId, parentId, CommunityInput.pageOffset(page, size), size);
        return TableDataInfo.success(rows, comments.count(postId, parentId));
    }

    @Transactional
    public long create(long postId, CreateRequest request) {
        requireId(postId);
        long userId = access.writer();
        Detail post = access.openForDiscussion(postId);
        if (request == null) throw CommunityInput.invalid();
        Long parentId = request.getParentCommentId();
        Long parentAuthorId = null;
        if (parentId != null) {
            CommunityInput.requirePositiveId(parentId);
            parentAuthorId = comments.lockVisibleParent(parentId, postId, CommentStatus.VISIBLE.name());
            if (parentAuthorId == null) {
                throw missing();
            }
        }
        String content = CommunityInput.requiredText(request.getContent(), CommunityInput.MAX_COMMENT_CONTENT);
        long commentId = IdWorker.getId();
        if (comments.insert(commentId, postId, parentId, userId, content, CommentStatus.VISIBLE.name()) != 1) {
            throw new IllegalStateException("评论写入不完整");
        }
        String location = "帖子 #" + postId + " 的评论 #" + commentId + "，请打开讨论查看。";
        if (parentAuthorId != null && parentAuthorId != userId) {
            notifications.notifyUser(userId, parentAuthorId, REPLY_TITLE, location);
        }
        if (post.getAuthorId() != userId && !post.getAuthorId().equals(parentAuthorId)) {
            notifications.notifyUser(userId, post.getAuthorId(), NOTIFICATION_TITLE, location);
        }
        return commentId;
    }

    @Transactional
    public void delete(long postId, long commentId) {
        requireId(postId);
        requireId(commentId);
        long userId = access.writer();
        access.visibleForUpdate(postId);
        int changed = comments.deleteOwned(commentId, postId, userId,
                CommentStatus.VISIBLE.name(), CommentStatus.DELETED.name());
        if (changed != 1) throw missing();
    }

    private void requireParentInThread(long postId, Long parentId) {
        if (parentId == null) return;
        String status = comments.selectThreadParentStatus(parentId, postId);
        if (status == null) throw missing();
    }

    private static void requireId(long id) {
        if (id <= 0) throw CommunityInput.invalid();
    }

    private static ServiceException missing() {
        return new ServiceException(ResultCode.FAILED_NOT_EXISTS);
    }
}
