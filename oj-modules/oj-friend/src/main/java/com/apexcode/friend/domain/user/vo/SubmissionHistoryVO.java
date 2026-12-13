package com.apexcode.friend.domain.user.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Getter
@Setter
public class SubmissionHistoryVO {
    @JsonSerialize(using = ToStringSerializer.class)
    private Long submitId;
    private Long questionId;
    private Long examId;
    private Integer programType;
    private String status;
    private Integer pass;
    private Integer score;
    private String exeMessage;
    private LocalDateTime createTime;
    private LocalDateTime judgeFinishTime;
}
