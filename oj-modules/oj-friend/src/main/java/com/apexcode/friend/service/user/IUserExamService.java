package com.apexcode.friend.service.user;

import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.friend.domain.exam.dto.ExamDTO;
import com.apexcode.friend.domain.exam.dto.ExamQueryDTO;

/**
 * @ClassName IUserExamService
 * @Description
 * @Author ZJX
 * @Date 2025/3/19 21:16
 * @Version 1.0
 **/
public interface IUserExamService {

    int enter(String token, Long examId);

    TableDataInfo list(ExamQueryDTO examQueryDTO);
}
