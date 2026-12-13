package com.apexcode.friend.community.question.mapper;

import com.apexcode.common.core.community.CommunityVocabulary.QuestionStatus;
import com.apexcode.friend.community.question.model.CommunityQuestionModels.ClarificationView;
import com.apexcode.friend.community.question.model.CommunityQuestionModels.OwnQuestionView;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface CommunityQuestionMapper {
    // 只取一次数据库时间，避免在两次查询间跨过开赛或结束时刻。
    @Select("""
            SELECT EXISTS(SELECT 1 FROM tb_exam e
                WHERE e.exam_id=#{examId} AND e.status=#{published} AND e.start_time<=NOW(3)
                  AND (e.end_time<=NOW(3) OR EXISTS(
                      SELECT 1 FROM tb_user_exam m WHERE m.exam_id=e.exam_id AND m.user_id=#{userId})))
            """)
    boolean canRead(@Param("examId") long examId, @Param("userId") long userId, @Param("published") int published);

    @Insert("""
            INSERT INTO tb_community_contest_question(question_id,exam_id,asker_id,question_content,question_status)
            SELECT #{questionId},e.exam_id,m.user_id,#{content},#{openStatus}
            FROM tb_exam e JOIN tb_user_exam m ON e.exam_id=m.exam_id
            WHERE e.exam_id=#{examId} AND m.user_id=#{askerId} AND e.status=#{published}
                AND e.start_time<=NOW(3) AND NOW(3)<e.end_time
            """)
    int askDuringContest(@Param("questionId") long questionId, @Param("examId") long examId,
                         @Param("askerId") long askerId, @Param("content") String content,
                         @Param("published") int published, @Param("openStatus") QuestionStatus openStatus);

    @Select("""
            SELECT q.question_id AS questionId,q.exam_id AS examId,e.title AS examTitle,
                   q.question_content AS content,q.private_answer AS privateAnswer,
                   q.public_clarification AS publicClarification,q.question_status AS status,
                   q.create_time AS createTime,q.answer_time AS answerTime
            FROM tb_community_contest_question q JOIN tb_exam e ON e.exam_id=q.exam_id
            WHERE q.exam_id=#{examId} AND q.asker_id=#{userId}
            ORDER BY q.create_time DESC,q.question_id DESC LIMIT #{offset},#{pageSize}
            """)
    List<OwnQuestionView> listOwn(@Param("examId") long examId, @Param("userId") long userId,
                                  @Param("offset") long offset, @Param("pageSize") int pageSize);

    @Select("SELECT COUNT(*) FROM tb_community_contest_question WHERE exam_id=#{examId} AND asker_id=#{userId}")
    long countOwn(@Param("examId") long examId, @Param("userId") long userId);

    @Select("""
            SELECT q.public_clarification AS content,q.answer_time AS answerTime
            FROM tb_community_contest_question q JOIN tb_exam e ON e.exam_id=q.exam_id
            WHERE q.exam_id=#{examId} AND e.status=#{publishedStatus} AND q.public_clarification IS NOT NULL
            ORDER BY q.answer_time,q.question_id LIMIT #{offset},#{pageSize}
            """)
    List<ClarificationView> listClarifications(@Param("examId") long examId,
                                               @Param("publishedStatus") int publishedStatus,
                                               @Param("offset") long offset, @Param("pageSize") int pageSize);

    @Select("""
            SELECT COUNT(*) FROM tb_community_contest_question q JOIN tb_exam e ON e.exam_id=q.exam_id
            WHERE q.exam_id=#{examId} AND e.status=#{publishedStatus} AND q.public_clarification IS NOT NULL
            """)
    long countClarifications(@Param("examId") long examId, @Param("publishedStatus") int publishedStatus);
}
