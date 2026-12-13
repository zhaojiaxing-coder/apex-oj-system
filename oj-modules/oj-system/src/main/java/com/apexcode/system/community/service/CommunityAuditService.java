package com.apexcode.system.community.service;

import com.apexcode.common.core.community.CommunityVocabulary.ModerationTarget;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.common.core.enums.UserIdentity;
import com.apexcode.common.security.community.CommunityInput;
import com.apexcode.common.security.service.TokenService;
import com.apexcode.system.community.mapper.CommunityAuditMapper;
import com.apexcode.system.community.model.CommunityModerationModels.AuditLogView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CommunityAuditService {
    private final CommunityAuditMapper mapper;
    private final TokenService tokens;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public TableDataInfo list(String targetType, Long targetId, int pageNum, int pageSize) {
        tokens.requireUser(UserIdentity.ADMIN);
        String type = targetType == null || targetType.isBlank() ? null
                : CommunityInput.enumValue(targetType, ModerationTarget::valueOf).name();
        if (targetId != null) CommunityInput.requirePositiveId(targetId);
        int page = CommunityInput.pageNumber(pageNum);
        int size = CommunityInput.pageSize(pageSize);
        List<AuditLogView> rows = mapper.list(type, targetId, CommunityInput.pageOffset(page, size), size);
        return TableDataInfo.success(rows, mapper.count(type, targetId));
    }
}
