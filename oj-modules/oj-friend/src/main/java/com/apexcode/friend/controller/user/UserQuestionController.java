package com.apexcode.friend.controller.user;

import com.apexcode.api.domain.vo.UserQuestionResultVO;
import com.apexcode.common.core.controller.BaseController;
import com.apexcode.common.core.domain.R;
import com.apexcode.friend.domain.user.dto.UserSubmitDTO;
import com.apexcode.friend.domain.user.dto.SubmissionHistoryQueryDTO;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.friend.domain.user.vo.SubmissionDetailVO;
import com.apexcode.friend.domain.user.vo.SubmissionHistoryVO;
import com.github.pagehelper.PageInfo;
import com.apexcode.friend.service.user.IUserQuestionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * @ClassName UserQuestionController
 * @Description
 * @Author ZJX
 * @Date 2025/3/28 12:44
 * @Version 1.0
 **/
@RestController
@RequestMapping("/user/question")
public class UserQuestionController extends BaseController {
    @Autowired
    private IUserQuestionService userQuestionService;

    //用户代码提交   请求方法  地址  参数  响应数据结构
    @PostMapping("/submit")
    public R<UserQuestionResultVO> submit(@RequestBody UserSubmitDTO submitDTO) {
        return userQuestionService.submit(submitDTO);
    }

    @PostMapping("/rabbit/submit")
    public R<Long> rabbitSubmit(@RequestBody UserSubmitDTO submitDTO) {
        return R.ok(userQuestionService.rabbitSubmit(submitDTO));
    }

    @GetMapping("/exe/result")
    public  R<UserQuestionResultVO> exeResult(Long examId, Long questionId, String currentTime) {
        return R.ok(userQuestionService.exeResult(examId, questionId, currentTime));
    }

    @GetMapping("/submissions")
    public TableDataInfo submissions(SubmissionHistoryQueryDTO query) {
        List<SubmissionHistoryVO> rows = userQuestionService.submissionHistory(query);
        return TableDataInfo.success(rows, new PageInfo<>(rows).getTotal());
    }

    @GetMapping("/submissions/{submitId}")
    public R<SubmissionDetailVO> submissionDetail(@PathVariable Long submitId) {
        return R.ok(userQuestionService.submissionDetail(submitId));
    }

}
