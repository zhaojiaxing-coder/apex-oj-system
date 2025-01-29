package com.apexcode.system.controller.exam;

import com.apexcode.common.core.controller.BaseController;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.system.domain.exam.dto.ExamQueryDTO;
import com.apexcode.system.service.exam.IExamService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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
}
