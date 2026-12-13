package com.apexcode.system.community.service;

import com.apexcode.common.core.community.CommunityVocabulary.ModerationAction;
import com.apexcode.common.core.community.CommunityVocabulary.ModerationTarget;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.core.enums.UserIdentity;
import com.apexcode.common.mybatis.message.InboxNotificationService;
import com.apexcode.common.security.community.CommunityInput;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.common.security.service.TokenService;
import com.apexcode.system.community.mapper.CommunityAuditMapper;
import com.apexcode.system.community.mapper.CommunityMuteMapper;
import com.apexcode.system.community.model.CommunityModerationModels.MuteRequest;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CommunityUserMuteService {
    private static final String MUTE_TITLE = "社区参与权限已调整";
    private static final String MUTE_CONTENT = "你的社区参与权限已调整。如有疑问，请联系平台管理员。";

    private final CommunityMuteMapper mapper;
    private final CommunityAuditMapper auditMapper;
    private final TokenService tokens;
    private final InboxNotificationService notifications;

    @Transactional
    public void mute(long userId, MuteRequest request) {
        requireId(userId);
        long operatorId = tokens.requireUser(UserIdentity.ADMIN);
        if (request == null) throw CommunityInput.invalid();
        String reason = CommunityInput.requiredText(request.getReason(), CommunityInput.MAX_REASON_LENGTH);
        if (mapper.lockUser(userId) == null) throw missing();
        if (request.getExpiresAt() != null && !mapper.isFuture(request.getExpiresAt())) throw CommunityInput.invalid();
        if (mapper.upsert(userId, request.getExpiresAt(), reason, operatorId) <= 0) {
            throw new IllegalStateException("社区禁言状态写入失败");
        }
        recordLog(operatorId, ModerationAction.MUTE, userId, reason);
        notifications.notifyUser(operatorId, userId, MUTE_TITLE, MUTE_CONTENT);
    }

    @Transactional
    public void unmute(long userId, String reason) {
        requireId(userId);
        long operatorId = tokens.requireUser(UserIdentity.ADMIN);
        String detail = CommunityInput.requiredText(reason, CommunityInput.MAX_REASON_LENGTH);
        if (mapper.lockUser(userId) == null || mapper.delete(userId) != 1) throw missing();
        recordLog(operatorId, ModerationAction.UNMUTE, userId, detail);
        notifications.notifyUser(operatorId, userId, MUTE_TITLE, "你的社区参与权限限制已解除。你可以重新参与社区交流。");
    }

    private void recordLog(long operatorId, ModerationAction action, long userId, String reason) {
        if (auditMapper.insert(IdWorker.getId(), operatorId, action.name(), ModerationTarget.USER.name(),
                userId, null, reason) != 1) throw new IllegalStateException("社区治理审计记录写入失败");
    }

    private static void requireId(long id) {
        if (id <= 0) throw CommunityInput.invalid();
    }

    private static ServiceException missing() {
        return new ServiceException(ResultCode.FAILED_NOT_EXISTS);
    }
}
