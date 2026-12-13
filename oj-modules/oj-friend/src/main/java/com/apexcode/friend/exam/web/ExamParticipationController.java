package com.apexcode.friend.exam.web;

import com.apexcode.common.core.constants.HttpConstants;
import com.apexcode.common.core.controller.BaseController;
import com.apexcode.common.core.domain.PageQueryDTO;
import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.friend.exam.model.ExamRequests.ExamListQuery;
import com.apexcode.friend.exam.model.ExamRequests.ExamRegistrationRequest;
import com.apexcode.friend.exam.service.ExamParticipationService;
import com.apexcode.friend.user.access.CheckUserStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user/exam")
@RequiredArgsConstructor
public class ExamParticipationController extends BaseController {

    private final ExamParticipationService participationService;

    @CheckUserStatus
    @PostMapping("/enter")
    public R<Void> enter(@RequestHeader(HttpConstants.AUTHENTICATION) String token,
                         @RequestBody ExamRegistrationRequest examDTO) {
        return toR(participationService.enter(token, examDTO.getExamId()));
    }

    @GetMapping("/rank")
    public TableDataInfo rank(@RequestParam Long examId, PageQueryDTO page) {
        return getTableDataInfo(participationService.rank(examId, page));
    }

    @GetMapping("/list")
    public TableDataInfo list(ExamListQuery examQueryDTO) {
        return participationService.list(examQueryDTO);
    }
}
