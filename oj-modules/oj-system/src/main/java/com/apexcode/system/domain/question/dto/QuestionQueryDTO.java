package com.apexcode.system.domain.question.dto;


import com.apexcode.common.core.domain.PageQueryDTO;
import lombok.Getter;
import lombok.Setter;

import java.util.Set;

@Getter
@Setter
public class QuestionQueryDTO extends PageQueryDTO {

    private Integer difficulty;

    private String title;

    private String excludeIdStr; // 特殊字符 分割题目

    private Set<Long> excludeIdSet; // 已经添加的题目列表
}
