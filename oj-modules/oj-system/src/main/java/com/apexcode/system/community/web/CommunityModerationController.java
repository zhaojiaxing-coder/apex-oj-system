package com.apexcode.system.community.web;

import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.system.community.model.CommunityModerationModels.AnswerRequest;
import com.apexcode.system.community.model.CommunityModerationModels.ContentActionRequest;
import com.apexcode.system.community.model.CommunityModerationModels.MuteRequest;
import com.apexcode.system.community.model.CommunityModerationModels.PageQuery;
import com.apexcode.system.community.model.CommunityModerationModels.ResolveReportRequest;
import com.apexcode.system.community.service.CommunityAuditService;
import com.apexcode.system.community.service.CommunityContentModerationService;
import com.apexcode.system.community.service.CommunityQuestionAdminService;
import com.apexcode.system.community.service.CommunityReportService;
import com.apexcode.system.community.service.CommunityUserMuteService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/community/moderation")
@RequiredArgsConstructor
public class CommunityModerationController {
    private final CommunityReportService reportService;
    private final CommunityContentModerationService contentService;
    private final CommunityAuditService auditService;
    private final CommunityQuestionAdminService questionService;
    private final CommunityUserMuteService muteService;

    @GetMapping("/reports")
    public TableDataInfo reports(@RequestParam(defaultValue = "1") int pageNum,
                                 @RequestParam(defaultValue = "20") int pageSize) {
        return reportService.listPending(pageNum, pageSize);
    }

    @GetMapping("/logs")
    public TableDataInfo logs(@RequestParam(required = false) String targetType,
                              @RequestParam(required = false) Long targetId,
                              @RequestParam(defaultValue = "1") int pageNum,
                              @RequestParam(defaultValue = "20") int pageSize) {
        return auditService.list(targetType, targetId, pageNum, pageSize);
    }

    @PutMapping("/reports/{reportId}")
    public R<Void> resolveReport(@PathVariable long reportId, @RequestBody ResolveReportRequest request) {
        reportService.resolve(reportId, request);
        return R.ok();
    }

    @PutMapping("/posts/{postId}")
    public R<Void> moderatePost(@PathVariable long postId, @RequestBody ContentActionRequest request) {
        contentService.moderatePost(postId, request);
        return R.ok();
    }

    @PutMapping("/comments/{commentId}")
    public R<Void> moderateComment(@PathVariable long commentId, @RequestBody ContentActionRequest request) {
        contentService.moderateComment(commentId, request);
        return R.ok();
    }

    @PutMapping("/users/{userId}/mute")
    public R<Void> mute(@PathVariable long userId, @RequestBody MuteRequest request) {
        muteService.mute(userId, request);
        return R.ok();
    }

    @DeleteMapping("/users/{userId}/mute")
    public R<Void> unmute(@PathVariable long userId, @RequestParam String reason) {
        muteService.unmute(userId, reason);
        return R.ok();
    }

    @GetMapping("/questions")
    public TableDataInfo questions(PageQuery query) {
        return questionService.list(query);
    }

    @PutMapping("/questions/{questionId}")
    public R<Void> answerQuestion(@PathVariable long questionId, @RequestBody AnswerRequest request) {
        questionService.answer(questionId, request);
        return R.ok();
    }
}
