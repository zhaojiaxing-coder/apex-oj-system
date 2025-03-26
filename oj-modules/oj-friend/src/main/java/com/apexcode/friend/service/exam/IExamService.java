package com.apexcode.friend.service.exam;

import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.friend.domain.exam.dto.ExamQueryDTO;
import com.apexcode.friend.domain.exam.vo.ExamVO;

import java.util.List;

/**
 * @ClassName IExamService
 * @Description
 * @Author ZJX
 * @Date 2025/2/6 18:04
 * @Version 1.0
 **/
public interface IExamService {
    List<ExamVO> list(ExamQueryDTO examQueryDTO);

    TableDataInfo redisList(ExamQueryDTO examQueryDTO);

    R<String> getFirstQuestion(Long examId);
}
