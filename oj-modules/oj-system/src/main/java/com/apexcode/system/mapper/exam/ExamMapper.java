package com.apexcode.system.mapper.exam;

import com.apexcode.system.domain.exam.Exam;
import com.apexcode.system.domain.exam.dto.ExamQueryDTO;
import com.apexcode.system.domain.exam.vo.ExamVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;


import java.util.List;
public interface ExamMapper extends BaseMapper<Exam> {

    List<ExamVO> selectExamList(ExamQueryDTO examQueryDTO);

}
