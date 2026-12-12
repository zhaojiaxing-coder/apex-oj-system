package com.apexcode.api.domain.dto;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class JudgeSubmitDTO {

    // 入口生成，Feign、MQ 重投和判题落库共用同一个 ID。
    private Long submitId;

    private Long userId;

    private Long examId;

    //编程语言类型（0 java 1 C++）
    private Integer programType;

    private Long questionId;

    //题目难度
    private Integer difficulty;

    //时间限制 ms
    private Long timeLimit;

    //空间限制 kb
    private Long spaceLimit;

    //拼装完整的用户代码  用户提交的代码 + main函数
    private String userCode;

    //输入数据
    private List<String> inputList;

    //期望输出数据
    private List<String> outputList;

    public void validate() {
        if (userId == null || questionId == null || !Integer.valueOf(0).equals(programType)
                || difficulty == null || difficulty < 1 || difficulty > 3) {
            throw new IllegalArgumentException("判题上下文不完整或题目难度无效");
        }
        JudgeSubmissionPolicy.validate(userCode, inputList, outputList, timeLimit, spaceLimit);
    }
}
