package com.apexcode.system.domain.exam.dto;


import com.apexcode.common.core.domain.PageQueryDTO;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class ExamQueryDTO extends PageQueryDTO {

    private String title;

    private LocalDateTime startTime;

    private String endTime;
}
