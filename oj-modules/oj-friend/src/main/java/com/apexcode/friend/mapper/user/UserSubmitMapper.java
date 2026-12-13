package com.apexcode.friend.mapper.user;

import com.apexcode.friend.domain.user.UserSubmit;
import com.apexcode.api.domain.dto.JudgeSubmitDTO;
import com.apexcode.friend.domain.user.dto.SubmissionHistoryQueryDTO;
import com.apexcode.friend.domain.user.vo.SubmissionHistoryVO;
import com.apexcode.friend.domain.user.vo.SubmissionDetailVO;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import java.util.List;

/**
 * @ClassName UserSubmitMapper
 * @Description
 * @Author ZJX
 * @Date 2025/4/3 19:24
 * @Version 1.0
 **/
public interface UserSubmitMapper extends BaseMapper<UserSubmit> {
    boolean canSubmit(@Param("userId") Long userId, @Param("examId") Long examId,
                      @Param("questionId") Long questionId);

    UserSubmit selectCurrentUserSubmit(@Param("userId") Long userId, @Param("examId") Long examId,
                      @Param("questionId") Long questionId, @Param("currentTime") String currentTime);

    @Insert("INSERT INTO tb_user_submission (submit_id,user_id,question_id,exam_id,program_type,user_code,status,score,create_time) " +
            "VALUES (#{submitId},#{userId},#{questionId},#{examId},#{programType},#{userCode},'JUDGING',0,NOW(3))")
    int insertSubmission(JudgeSubmitDTO submission);

    @Update("UPDATE tb_user_submission SET status='SYSTEM_ERROR', exe_message=#{message}, judge_finish_time=NOW(3) " +
            "WHERE submit_id=#{submitId} AND status='JUDGING'")
    int failSubmission(@Param("submitId") Long submitId, @Param("message") String message);

    @Select("<script>SELECT submit_id AS submitId, question_id AS questionId, exam_id AS examId, " +
            "program_type AS programType, status, pass, score, exe_message AS exeMessage, " +
            "create_time AS createTime, judge_finish_time AS judgeFinishTime FROM tb_user_submission " +
            "WHERE user_id=#{userId} <if test='query.questionId != null'>AND question_id=#{query.questionId} </if> " +
            "<if test='query.examId != null'>AND exam_id=#{query.examId} </if> " +
            "<if test='query.status != null and query.status != &apos;INVALID&apos;'>AND status=#{query.status} </if> " +
            "<if test='query.status == &apos;INVALID&apos;'>AND 1=0 </if> " +
            "<if test='query.fromTime != null'>AND create_time &gt;= #{query.fromTime} </if> " +
            "<if test='query.toTime != null'>AND create_time &lt;= #{query.toTime} </if> " +
            "ORDER BY create_time DESC, submit_id DESC</script>")
    List<SubmissionHistoryVO> selectSubmissionHistory(@Param("userId") Long userId,
                                                       @Param("query") SubmissionHistoryQueryDTO query);

    @Select("SELECT submit_id AS submitId,user_id AS userId,question_id AS questionId,exam_id AS examId, " +
            "program_type AS programType,user_code AS userCode,status,pass,score,exe_message AS exeMessage, " +
            "case_judge_res AS caseJudgeRes,create_time AS createTime,judge_finish_time AS judgeFinishTime " +
            "FROM tb_user_submission WHERE user_id=#{userId} AND submit_id=#{submitId}")
    SubmissionDetailVO selectSubmissionDetail(@Param("userId") Long userId, @Param("submitId") Long submitId);
}


