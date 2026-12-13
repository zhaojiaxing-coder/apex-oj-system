package com.apexcode.friend.community.access;

import com.apexcode.common.core.enums.PublicationStatus;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.core.enums.UserIdentity;
import com.apexcode.common.core.enums.UserStatus;
import com.apexcode.common.security.community.CommunityInput;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.common.security.service.TokenService;
import com.apexcode.friend.community.access.mapper.CommunityAccessMapper;
import com.apexcode.friend.community.post.mapper.CommunityPostMapper;
import com.apexcode.friend.community.post.model.CommunityPostModels.Detail;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CommunityAccess {
    private final TokenService tokens;
    private final CommunityAccessMapper users;
    private final CommunityPostMapper posts;

    public long reader() {
        return tokens.requireUser(UserIdentity.ORDINARY);
    }

    /** 必须在业务写事务内首先取得用户锁，避免读取到禁言前的旧快照。 */
    public long writer() {
        long uid = reader();
        Integer status = users.lockUserStatus(uid);
        if (status == null) throw missing();
        if (!UserStatus.ACTIVE.getValue().equals(status)) throw new ServiceException(ResultCode.FAILED_USER_BANNED);
        if (users.isMuted(uid)) throw new ServiceException(ResultCode.FAILED_COMMUNITY_MUTED);
        return uid;
    }

    public void requireFinishedExam(Long examId) {
        CommunityInput.requirePositiveId(examId);
        if (users.lockFinishedExam(examId, PublicationStatus.PUBLISHED.code()) == null) throw missing();
    }

    public Detail visibleForUpdate(long postId) {
        CommunityInput.requirePositiveId(postId);
        Detail post = posts.lockVisiblePost(postId, PublicationStatus.PUBLISHED.code());
        if (post == null) throw missing();
        return post;
    }

    public Detail openForDiscussion(long postId) {
        Detail post = visibleForUpdate(postId);
        if (post.isLocked()) throw new ServiceException(ResultCode.FAILED_CONTENT_LOCKED);
        return post;
    }

    public static ServiceException missing() {
        return new ServiceException(ResultCode.FAILED_NOT_EXISTS);
    }
}
