package com.apexcode.friend.community.question.web;

import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.friend.community.question.model.CommunityQuestionModels.AskRequest;
import com.apexcode.friend.community.question.service.CommunityQuestionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/community/exams/{examId}")
@RequiredArgsConstructor
public class CommunityQuestionController {
    private final CommunityQuestionService service;

    @PostMapping("/questions")
    public R<String> ask(@PathVariable long examId, @RequestBody AskRequest request) {
        return R.ok(Long.toString(service.ask(examId, request)));
    }

    @GetMapping("/questions")
    public TableDataInfo ownQuestions(@PathVariable long examId,
                                     @RequestParam(defaultValue = "1") int pageNum,
                                     @RequestParam(defaultValue = "20") int pageSize) {
        return service.ownQuestions(examId, pageNum, pageSize);
    }

    @GetMapping("/clarifications")
    public TableDataInfo clarifications(@PathVariable long examId,
                                        @RequestParam(defaultValue = "1") int pageNum,
                                        @RequestParam(defaultValue = "20") int pageSize) {
        return service.clarifications(examId, pageNum, pageSize);
    }
}
