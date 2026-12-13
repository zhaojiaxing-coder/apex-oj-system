package com.apexcode.system.service.learning;

import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.core.enums.UserIdentity;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.common.security.service.TokenService;
import com.apexcode.system.domain.learning.CollectionAdminView;
import com.apexcode.system.domain.learning.LearningCollectionDTO;
import com.apexcode.system.mapper.learning.CollectionAdminMapper;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CollectionAdminService {
    private final CollectionAdminMapper mapper;
    private final TokenService tokens;

    @Transactional(readOnly = true)
    public TableDataInfo list(int pageNum, int pageSize) {
        tokens.requireUser(UserIdentity.ADMIN);
        int size = Math.clamp(pageSize, 1, 100);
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
    public Long create(LearningCollectionDTO draft) {
        long adminId = tokens.requireUser(UserIdentity.ADMIN);
        validate(draft);
        checkQuestions(draft.getQuestionIds());
        long id = IdWorker.getId();
        mapper.create(id, draft, adminId);
        addItems(id, draft.getQuestionIds());
        return id;
    }

    @Transactional
    public void edit(LearningCollectionDTO draft) {
        tokens.requireUser(UserIdentity.ADMIN);
        validate(draft);
        int status = lock(draft.getCollectionId());
        List<Long> ids = draft.getQuestionIds();
        if (status == 1 && ids.isEmpty()) throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        checkQuestions(ids);
        mapper.edit(draft);
        mapper.clearItems(draft.getCollectionId());
        addItems(draft.getCollectionId(), ids);
    }

    @Transactional
    public void publish(long id, int status) {
        tokens.requireUser(UserIdentity.ADMIN);
        if (status != 0 && status != 1) throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        if (lock(id) == status) return;
        if (status == 1) {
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

    private void validate(LearningCollectionDTO draft) {
        if (draft == null || draft.getTitle() == null || draft.getTitle().isBlank()
                || draft.getTitle().strip().length() > 100
                || (draft.getDescription() != null && draft.getDescription().length() > 1000)) {
            throw new ServiceException(ResultCode.FAILED_PARAMS_VALIDATE);
        }
        List<Long> ids = draft.getQuestionIds();
        if (ids == null || ids.size() > 500 || ids.stream().anyMatch(id -> id == null || id <= 0)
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
