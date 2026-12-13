package com.apexcode.friend.community.access.mapper;

import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/** 管理员禁言与用户写入锁同一行。先取用户锁，再读取当前限制。 */
public interface CommunityAccessMapper {
    @Select("SELECT status FROM tb_user WHERE user_id=#{userId} FOR UPDATE")
    Integer lockUserStatus(long userId);

    @Select("""
            SELECT EXISTS(SELECT 1 FROM tb_community_user_mute WHERE user_id=#{userId}
              AND (expires_at IS NULL OR expires_at>NOW(3)))
            """)
    boolean isMuted(long userId);

    @Select("""
            SELECT exam_id FROM tb_exam WHERE exam_id=#{examId}
                AND status=#{published} AND NOW(3)>=end_time FOR SHARE
            """)
    Long lockFinishedExam(@Param("examId") long examId, @Param("published") int published);
}
