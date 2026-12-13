package com.apexcode.system.community.mapper;

import com.apexcode.system.community.model.CommunityModerationModels.QuestionView;
import com.apexcode.system.community.model.CommunityModerationRecords.QuestionRecord;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface CommunityQuestionAdminMapper {
    String FILTER = """
            <where>
              <if test="status != null and status != 'ALL'">q.question_status=#{status}</if>
              <if test="examId != null">AND q.exam_id=#{examId}</if>
            </where>
            """;

    @Select("""
            <script>
            SELECT q.question_id AS questionId,q.exam_id AS examId,e.title AS examTitle,
                   q.asker_id AS askerId,u.nick_name AS askerName,q.question_content AS content,
                   q.private_answer AS privateAnswer,q.public_clarification AS publicClarification,
                   q.question_status AS status,q.create_time AS createTime,q.answer_time AS answerTime
            FROM tb_community_contest_question q LEFT JOIN tb_user u ON u.user_id=q.asker_id
            LEFT JOIN tb_exam e ON e.exam_id=q.exam_id
            """ + FILTER + """
            ORDER BY q.create_time DESC,q.question_id DESC LIMIT #{offset},#{pageSize}
            </script>
            """)
    List<QuestionView> list(@Param("examId") Long examId, @Param("status") String status,
                            @Param("offset") long offset, @Param("pageSize") int pageSize);

    @Select("<script>SELECT COUNT(*) FROM tb_community_contest_question q " + FILTER + "</script>")
    long count(@Param("examId") Long examId, @Param("status") String status);

    @Select("""
            SELECT q.question_id AS questionId,q.exam_id AS examId,q.asker_id AS askerId,q.question_status AS status
            FROM tb_community_contest_question q WHERE q.question_id=#{questionId} FOR UPDATE
            """)
    QuestionRecord lock(@Param("questionId") long questionId);

    @Update("""
            UPDATE tb_community_contest_question
            SET private_answer=#{privateAnswer},public_clarification=#{publicClarification},
                question_status=#{answeredStatus},answerer_id=#{answererId},answer_time=NOW(3)
            WHERE question_id=#{questionId} AND question_status=#{openStatus}
            """)
    int answer(@Param("questionId") long questionId,
               @Param("privateAnswer") String privateAnswer,
               @Param("publicClarification") String publicClarification,
               @Param("answeredStatus") String answeredStatus,
               @Param("answererId") long answererId, @Param("openStatus") String openStatus);
}
