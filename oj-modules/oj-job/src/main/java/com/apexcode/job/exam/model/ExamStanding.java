package com.apexcode.job.exam.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ExamStanding {

    private Long examId;

    private Long userId;

    private int score;

    private Integer examRank;
}
