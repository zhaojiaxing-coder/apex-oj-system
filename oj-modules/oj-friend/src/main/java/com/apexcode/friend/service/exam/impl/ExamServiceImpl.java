package com.apexcode.friend.service.exam.impl;

import com.apexcode.friend.domain.exam.dto.ExamQueryDTO;
import com.apexcode.friend.domain.exam.vo.ExamVO;
import com.apexcode.friend.mapper.exam.ExamMapper;
import com.apexcode.friend.service.exam.IExamService;
import com.github.pagehelper.PageHelper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @ClassName ExamServiceImpl
 * @Description
 * @Author ZJX
 * @Date 2025/2/6 18:05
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
}
