package com.apexcode.api.domain.vo;


import com.apexcode.api.domain.UserExeResult;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;

import java.util.List;


@Getter
@Setter
public class UserQuestionResultVO {
    private Long submitId;
    private String submissionStatus;
    //是够通过标识
    private Integer pass; // 0  未通过  1 通过

    private String exeMessage; //异常信息

    private List<UserExeResult> userExeResultList;

    @JsonIgnore
    private Integer score;
}
