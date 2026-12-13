package com.apexcode.system.learning.service;

import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.common.core.enums.PublicationStatus;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.core.enums.UserIdentity;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.common.security.service.TokenService;
import com.apexcode.system.learning.mapper.CollectionAdminMapper;
import com.apexcode.system.learning.model.CollectionAdminView;
import com.apexcode.system.learning.model.SaveCollectionRequest;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CollectionAdminService {
    private static final int MAX_QUESTIONS = 500;
    private static final int MAX_TITLE_LENGTH = 100;
    private static final int MAX_DESCRIPTION_LENGTH = 1000;
    private static final int MAX_PAGE_SIZE = 100;

    private final CollectionAdminMapper mapper;
    private final TokenService tokens;

    @Transactional(readOnly = true)
    public TableDataInfo list(int pageNum, int pageSize) {
        tokens.requireUser(UserIdentity.ADMIN);
        int size = Math.clamp(pageSize, 1, MAX_PAGE_SIZE);
        return TableDataInfo.success(mapper.list((Math.max(pageNum, 1) - 1L) * size, size), mapper.count());
    }

    @Transactional(readOnly = true)
    public CollectionAdminView detail(long id) {
        tokens.requireUser(UserIdentity.ADMIN);
        CollectionAdminView view = mapper.detail(id);
        if (view == null) throw new ServiceException(ResultCode.FAILED_NOT_EXISTS);
        view.setQuestionIds(mapper.questionIds(id));
        return view;
    }

    @Transactional
    public Long create(SaveCollectionRequest draft) {
        long adminId = tokens.requireUser(UserIdentity.ADMIN);
        validate(draft);
        checkQuestions(draft.getQuestionIds());
        long id = IdWorker.getId();
        mapper.create(id, draft, adminId);
        addItems(id, draft.getQuestionIds());
        return id;
    }

    @Transactional
    public void edit(SaveCollectionRequest draft) {
        tokens.requireUser(UserIdentity.ADMIN);
        validate(draft);
        int status = lock(draft.getCollectionId());
        List<Long> ids = draft.getQuestionIds();
        if (PublicationStatus.PUBLISHED.matches(status) && ids.isEmpty()) throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        checkQuestions(ids);
        mapper.edit(draft);
        mapper.clearItems(draft.getCollectionId());
        addItems(draft.getCollectionId(), ids);
    }

    @Transactional
    public void publish(long id, int status) {
        tokens.requireUser(UserIdentity.ADMIN);
        if (!PublicationStatus.supports(status)) throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        if (lock(id) == status) return;
        if (PublicationStatus.PUBLISHED.matches(status)) {
            List<Long> ids = mapper.questionIds(id).stream().map(Long::valueOf).toList();
            if (ids.isEmpty()) throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
            checkQuestions(ids);
        }
        mapper.publish(id, status);
    }

    private int lock(Long id) {
        if (id == null || id <= 0) throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        Integer status = mapper.lockStatus(id);
        if (status == null) throw new ServiceException(ResultCode.FAILED_NOT_EXISTS);
        return status;
    }

    private void validate(SaveCollectionRequest draft) {
        if (draft == null || draft.getTitle() == null || draft.getTitle().isBlank()
                || draft.getTitle().strip().length() > MAX_TITLE_LENGTH
                || (draft.getDescription() != null && draft.getDescription().length() > MAX_DESCRIPTION_LENGTH)) {
            throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        }
        List<Long> ids = draft.getQuestionIds();
        if (ids == null || ids.size() > MAX_QUESTIONS || ids.stream().anyMatch(id -> id == null || id <= 0)
                || new HashSet<>(ids).size() != ids.size()) {
            throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        }
        draft.setTitle(draft.getTitle().strip());
        if (draft.getSortOrder() == null) draft.setSortOrder(0);
    }

    private void checkQuestions(List<Long> ids) {
        if (!ids.isEmpty() && mapper.lockQuestions(ids).size() != ids.size()) {
            throw new ServiceException(ResultCode.FAILED_NOT_EXISTS);
        }
    }

    private void addItems(long id, List<Long> ids) {
        if (!ids.isEmpty()) {
            mapper.addItems(id, ids.stream().map(q -> new CollectionAdminMapper.Item(IdWorker.getId(), q)).toList());
        }
    }
}
