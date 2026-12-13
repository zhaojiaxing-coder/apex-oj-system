package com.apexcode.friend.exam.web;

import com.apexcode.common.core.controller.BaseController;
import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.friend.exam.model.ExamRequests.ExamListQuery;
import com.apexcode.friend.exam.service.ExamQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/exam")
@RequiredArgsConstructor
public class ExamController extends BaseController {

    private final ExamQueryService examService;

    @GetMapping("/semiLogin/list")
    public TableDataInfo list(ExamListQuery examQueryDTO) {
        return getTableDataInfo(examService.list(examQueryDTO));
    }

    @GetMapping("/semiLogin/redis/list")
    public TableDataInfo redisList(ExamListQuery examQueryDTO) {
        return examService.redisList(examQueryDTO);
    }

    @GetMapping("/getFirstQuestion")
    public R<String> getFirstQuestion(Long examId) {
        return R.ok(examService.getFirstQuestion(examId));
    }
}
