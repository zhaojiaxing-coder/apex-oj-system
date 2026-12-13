package com.apexcode.friend.submission.web;

import com.apexcode.api.domain.vo.UserQuestionResultVO;
import com.apexcode.common.core.controller.BaseController;
import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.friend.submission.model.SubmissionHistoryVO;
import com.apexcode.friend.submission.model.SubmissionHistoryVO.SubmissionDetailVO;
import com.apexcode.friend.submission.model.SubmissionRequests.SubmissionHistoryQuery;
import com.apexcode.friend.submission.model.SubmissionRequests.SubmitCodeRequest;
import com.apexcode.friend.submission.service.SubmissionQueryService;
import com.apexcode.friend.submission.service.SubmissionService;
import com.github.pagehelper.PageInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/user/question")
@RequiredArgsConstructor
public class SubmissionController extends BaseController {
    private final SubmissionService submissionService;
    private final SubmissionQueryService queries;

    @PostMapping("/submit")
    public R<UserQuestionResultVO> submit(@RequestBody SubmitCodeRequest submitDTO) {
        return submissionService.submit(submitDTO);
    }

    @PostMapping("/rabbit/submit")
    public R<Long> rabbitSubmit(@RequestBody SubmitCodeRequest submitDTO) {
        return R.ok(submissionService.submitAsync(submitDTO));
    }

    @GetMapping("/exe/result")
    public R<UserQuestionResultVO> exeResult(Long examId, Long questionId, String currentTime) {
        return R.ok(queries.latestResult(examId, questionId, currentTime));
    }

    @GetMapping("/submissions")
    public TableDataInfo submissions(SubmissionHistoryQuery query) {
        List<SubmissionHistoryVO> rows = queries.submissionHistory(query);
        return TableDataInfo.success(rows, new PageInfo<>(rows).getTotal());
    }

    @GetMapping("/submissions/{submitId}")
    public R<SubmissionDetailVO> submissionDetail(@PathVariable Long submitId) {
        return R.ok(queries.submissionDetail(submitId));
    }
}
