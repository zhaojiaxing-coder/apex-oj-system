package com.apexcode.friend.controller.user;

import com.apexcode.api.domain.vo.UserQuestionResultVO;
import com.apexcode.common.core.domain.R;
import com.apexcode.friend.domain.user.dto.UserSubmitDTO;
import com.apexcode.friend.service.user.IUserQuestionService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @ClassName UserQuestionController
 * @Description
 * @Author ZJX
 * @Date 2025/3/28 12:44
 * @Version 1.0
 **/
@RestController
@RequestMapping("/user/question")
public class UserQuestionController {
    @Autowired
    private IUserQuestionService userQuestionService;

    //用户代码提交   请求方法  地址  参数  响应数据结构
    @PostMapping("/submit")
    public R<UserQuestionResultVO> submit(@RequestBody UserSubmitDTO submitDTO) {
        return userQuestionService.submit(submitDTO);
    }

}
