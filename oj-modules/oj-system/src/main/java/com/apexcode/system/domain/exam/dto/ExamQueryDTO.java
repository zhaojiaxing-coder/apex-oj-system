package com.apexcode.system.domain.exam.dto;


import com.apexcode.common.core.domain.PageQueryDTO;
import lombok.Getter;
import lombok.Setter;


@Getter
@Setter
public class ExamQueryDTO extends PageQueryDTO {

    private String title;

    private String startTime;

    private String endTime;
}
