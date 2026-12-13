package com.apexcode.job.exam.mapper;

import com.apexcode.job.exam.model.ExamStanding;
import com.apexcode.job.exam.model.UserExam;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

public interface UserExamMapper extends BaseMapper<UserExam> {

    @Select("SELECT exam_id FROM tb_exam WHERE exam_id = #{examId} AND status = 1 AND end_time <= NOW() FOR UPDATE")
    Long lockFinishedExam(Long examId);

    void updateUserScoreAndRank(ExamStanding score);
}
