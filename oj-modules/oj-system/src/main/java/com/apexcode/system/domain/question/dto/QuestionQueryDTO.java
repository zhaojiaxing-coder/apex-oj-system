package com.apexcode.system.domain.question.dto;


import lombok.Getter;
import lombok.Setter;

import java.util.Set;

@Getter
@Setter
public class QuestionQueryDTO  {

    private Integer difficulty;

    private String title;

    private Integer pageSize = 10; // 数据

    private Integer pageNum = 1; // 第几页
}
