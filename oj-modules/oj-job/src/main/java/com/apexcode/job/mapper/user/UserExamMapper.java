package com.apexcode.job.mapper.user;

import com.apexcode.job.domain.user.UserExam;
import com.apexcode.job.domain.user.UserScore;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Select;

public interface UserExamMapper extends BaseMapper<UserExam> {

    @Select("SELECT exam_id FROM tb_exam WHERE exam_id = #{examId} AND status = 1 AND end_time <= NOW() FOR UPDATE")
    Long lockFinishedExam(Long examId);

    void updateUserScoreAndRank(UserScore score);
}
