package com.apexcode.system.controller.exam;

import com.apexcode.common.core.controller.BaseController;
import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.system.domain.exam.dto.ExamAddDTO;
import com.apexcode.system.domain.exam.dto.ExamEditDTO;
import com.apexcode.system.domain.exam.dto.ExamQueryDTO;
import com.apexcode.system.domain.exam.dto.ExamQuestionAddDTO;
import com.apexcode.system.domain.exam.vo.ExamDetailVO;
import com.apexcode.system.service.exam.IExamService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * @ClassName ExamController
 * @Description
 * @Author ZJX
 * @Date 2025/1/29 16:52
 * @Version 1.0
 **/

@RestController
@RequestMapping("/exam")
public class ExamController extends BaseController {

    @Autowired
    private IExamService examService;

    @GetMapping("/list")
    public TableDataInfo list(ExamQueryDTO examQueryDTO){
        return getTableDataInfo(examService.list(examQueryDTO));
    }



    @PostMapping("/add")
    public R<Void> add(@RequestBody ExamAddDTO examAddDTO){
        return toR(examService.add(examAddDTO));
    }

    @PostMapping("/question/add")
    public R<Void> questionAdd(@RequestBody ExamQuestionAddDTO examQuestionAddDTO) {
        return toR(examService.questionAdd(examQuestionAddDTO));
    }

    @DeleteMapping("/question/delete")
    public R<Void> questionDelete(Long examId, Long questionId) {
        return toR(examService.questionDelete(examId, questionId));
    }

    @GetMapping("/detail")
    public R<ExamDetailVO> detail(Long examId){
        return R.ok(examService.detail(examId));
    }

    @PutMapping("/edit")
    public R<Void> edit(@RequestBody ExamEditDTO examEditDTO){
        return toR(examService.edit(examEditDTO));
    }

    @DeleteMapping("/delete")
    public R<Void> delete(Long examId){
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
