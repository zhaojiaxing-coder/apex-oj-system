package com.apexcode.system.service.exam.impl;

import cn.hutool.core.bean.BeanUtil;
import com.apexcode.system.domain.exam.Exam;
import com.apexcode.system.domain.exam.dto.ExamAddDTO;
import com.apexcode.system.domain.exam.dto.ExamQueryDTO;
import com.apexcode.system.domain.exam.vo.ExamVO;
import com.apexcode.system.mapper.exam.ExamMapper;
import com.apexcode.system.service.exam.IExamService;
import com.github.pagehelper.PageHelper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @ClassName ExamServiceImpl
 * @Description
 * @Author ZJX
 * @Date 2025/1/29 17:01
 * @Version 1.0
 **/
@Service
public class ExamServiceImpl implements IExamService {

    @Autowired
    private ExamMapper examMapper;

    @Override
    public List<ExamVO> list(ExamQueryDTO examQueryDTO) {
        PageHelper.startPage(examQueryDTO.getPageNum(), examQueryDTO.getPageSize());
        return examMapper.selectExamList(examQueryDTO);
    }

    @Override
    public int add(ExamAddDTO examAddDTO) {
        Exam exam = new Exam();
        BeanUtil.copyProperties(examAddDTO, exam);
       return examMapper.insert(exam);
    }
}
