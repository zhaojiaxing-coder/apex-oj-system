package com.apexcode.friend.learning.service;

import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.common.core.enums.PublicationStatus;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.core.enums.UserIdentity;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.common.security.service.TokenService;
import com.apexcode.friend.learning.mapper.LearningCollectionMapper;
import com.apexcode.friend.learning.model.CollectionView;
import com.apexcode.friend.learning.model.UpdateProgressRequest;
import com.apexcode.friend.learning.model.UpdateProgressRequest.Progress;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LearningCollectionService {
    private static final int MAX_PAGE_SIZE = 100;

    private final LearningCollectionMapper mapper;
    private final TokenService tokens;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public TableDataInfo list(boolean mine, int pageNum, int pageSize) {
        long uid = tokens.requireUser(UserIdentity.ORDINARY);
        int size = Math.clamp(pageSize, 1, MAX_PAGE_SIZE);
        long offset = (Math.max(1, pageNum) - 1L) * size;
        return TableDataInfo.success(mapper.list(uid, mine, offset, size), mapper.count(uid, mine));
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public CollectionView detail(long id) {
        return read(id, false);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public CollectionView progress(long id) {
        return read(id, true);
    }

    private CollectionView read(long id, boolean membersOnly) {
        long uid = tokens.requireUser(UserIdentity.ORDINARY);
        CollectionView view = mapper.detail(uid, id);
        if (view == null || (membersOnly && !view.isJoined())) {
            throw new ServiceException(ResultCode.FAILED_NOT_EXISTS);
        }
        view.setItems(mapper.items(uid, id));
        return view;
    }

    @Transactional
    public void join(long id) {
        long uid = tokens.requireUser(UserIdentity.ORDINARY);
        requirePublished(id);
        mapper.join(uid, id);
    }

    public void leave(long id) {
        mapper.leave(tokens.requireUser(UserIdentity.ORDINARY), id);
    }

    @Transactional
    public void setProgress(UpdateProgressRequest change) {
        long uid = tokens.requireUser(UserIdentity.ORDINARY);
        if (change == null || !Progress.supports(change.getStatus())
                || change.getCollectionId() == null || change.getCollectionId() <= 0
                || change.getQuestionId() == null || change.getQuestionId() <= 0) {
            throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        }
        long cid = change.getCollectionId();
        // 共享锁阻止改序/下架，成员行锁只串行化同一用户的退出与状态修改。
        requirePublished(cid);
        if (mapper.lockMembership(uid, cid) == null || !mapper.hasItem(cid, change.getQuestionId())) {
            throw new ServiceException(ResultCode.FAILED_NOT_EXISTS);
        }
        mapper.setProgress(uid, change);
    }

    private void requirePublished(long id) {
        if (!PublicationStatus.PUBLISHED.matches(mapper.lockStatus(id))) {
            throw new ServiceException(ResultCode.FAILED_NOT_EXISTS);
        }
    }
}
