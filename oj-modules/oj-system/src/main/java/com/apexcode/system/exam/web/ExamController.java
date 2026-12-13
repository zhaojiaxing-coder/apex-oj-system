package com.apexcode.system.exam.web;

import com.apexcode.common.core.controller.BaseController;
import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.system.exam.model.ExamDetailVO;
import com.apexcode.system.exam.model.ExamRequests.AddExamQuestionsRequest;
import com.apexcode.system.exam.model.ExamRequests.CreateExamRequest;
import com.apexcode.system.exam.model.ExamRequests.ExamListQuery;
import com.apexcode.system.exam.model.ExamRequests.UpdateExamRequest;
import com.apexcode.system.exam.service.ExamAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/exam")
@RequiredArgsConstructor
public class ExamController extends BaseController {

    private final ExamAdminService examService;

    @GetMapping("/list")
    public TableDataInfo list(ExamListQuery examQueryDTO) {
        return getTableDataInfo(examService.list(examQueryDTO));
    }

    @PostMapping("/add")
    public R<Void> add(@RequestBody CreateExamRequest examAddDTO) {
        return toR(examService.add(examAddDTO));
    }

    @PostMapping("/question/add")
    public R<Void> questionAdd(@RequestBody AddExamQuestionsRequest examQuestionAddDTO) {
        return toR(examService.questionAdd(examQuestionAddDTO));
    }

    @DeleteMapping("/question/delete")
    public R<Void> questionDelete(Long examId, Long questionId) {
        return toR(examService.questionDelete(examId, questionId));
    }

    @GetMapping("/detail")
    public R<ExamDetailVO> detail(Long examId) {
        return R.ok(examService.detail(examId));
    }

    @PutMapping("/edit")
    public R<Void> edit(@RequestBody UpdateExamRequest examEditDTO) {
        return toR(examService.edit(examEditDTO));
    }

    @DeleteMapping("/delete")
    public R<Void> delete(Long examId) {
        return toR(examService.delete(examId));
    }

    @PutMapping("/publish")  // 从未发布到发布 不是新增(Post)  Put请求具有幂等性  避免了重复请求而产生的不一致性
    public R<Void> publish(Long examId) {
        return toR(examService.publish(examId));
    }

    @PutMapping("/cancelPublish")
    public R<Void> cancelPublish(Long examId) {
        return toR(examService.cancelPublish(examId));
    }
}
