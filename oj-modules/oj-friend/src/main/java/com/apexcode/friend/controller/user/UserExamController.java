package com.apexcode.friend.controller.user;

import com.apexcode.common.core.constants.HttpConstants;
import com.apexcode.common.core.controller.BaseController;
import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.domain.PageQueryDTO;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.friend.aspect.CheckUserStatus;
import com.apexcode.friend.domain.exam.dto.ExamDTO;
import com.apexcode.friend.domain.exam.dto.ExamQueryDTO;
import com.apexcode.friend.service.user.IUserExamService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * @ClassName UserExamController
 * @Description
 * @Author ZJX
 * @Date 2025/3/19 21:14
 * @Version 1.0
 **/
@RestController
@RequestMapping("/user/exam")
public class UserExamController extends BaseController {

    @Autowired
    private IUserExamService userExamService;

    @CheckUserStatus
    @PostMapping("/enter")
    public R<Void> enter(@RequestHeader(HttpConstants.AUTHENTICATION) String token,
                         @RequestBody ExamDTO examDTO) {
        return toR(userExamService.enter(token, examDTO.getExamId()));
    }

    @GetMapping("/rank")
    public TableDataInfo rank(@RequestParam Long examId, PageQueryDTO page) {
        return getTableDataInfo(userExamService.rank(examId, page));
    }

    @GetMapping("/list")
    public TableDataInfo list(ExamQueryDTO examQueryDTO) {
        return userExamService.list(examQueryDTO);
    }
}
