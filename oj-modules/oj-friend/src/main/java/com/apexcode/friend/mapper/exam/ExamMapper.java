package com.apexcode.friend.mapper.exam;

import com.apexcode.friend.domain.exam.Exam;
import com.apexcode.friend.domain.exam.dto.ExamQueryDTO;
import com.apexcode.friend.domain.exam.vo.ExamVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import java.util.List;

/**
 * @ClassName ExamMapper
 * @Description
 * @Author ZJX
 * @Date 2025/2/6 18:09
 * @Version 1.0
 **/
public interface ExamMapper extends BaseMapper<Exam> {
    List<ExamVO> selectExamList(ExamQueryDTO examQueryDTO);
}
