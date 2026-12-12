package com.apexcode.friend.service.user;

import com.apexcode.common.core.domain.PageQueryDTO;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.friend.domain.exam.dto.ExamQueryDTO;
import com.apexcode.friend.domain.exam.vo.ExamRankVO;

import java.util.List;

/**
 * @ClassName IUserExamService
 * @Description
 * @Author ZJX
 * @Date 2025/3/19 21:16
 * @Version 1.0
 **/
public interface IUserExamService {

    int enter(String token, Long examId);

    List<ExamRankVO> rank(Long examId, PageQueryDTO page);

    TableDataInfo list(ExamQueryDTO examQueryDTO);
}
