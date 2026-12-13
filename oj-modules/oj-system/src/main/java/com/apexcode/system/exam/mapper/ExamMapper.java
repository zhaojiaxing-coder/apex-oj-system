package com.apexcode.system.exam.mapper;

import com.apexcode.system.exam.model.Exam;
import com.apexcode.system.exam.model.ExamRequests.ExamListQuery;
import com.apexcode.system.exam.model.ExamVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

import java.util.List;

public interface ExamMapper extends BaseMapper<Exam> {

    List<ExamVO> selectExamList(ExamListQuery examQueryDTO);
}
