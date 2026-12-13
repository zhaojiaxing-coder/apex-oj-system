package com.apexcode.system.community.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;

public interface CommunityMuteMapper {
    @Select("SELECT user_id FROM tb_user WHERE user_id=#{userId} FOR UPDATE")
    Long lockUser(@Param("userId") long userId);

    @Select("SELECT #{expiresAt}>NOW(3)")
    boolean isFuture(@Param("expiresAt") LocalDateTime expiresAt);

    @Insert("""
            INSERT INTO tb_community_user_mute(user_id,expires_at,reason,operator_id)
            VALUES(#{userId},#{expiresAt},#{reason},#{operatorId})
            ON DUPLICATE KEY UPDATE expires_at=#{expiresAt},reason=#{reason},
                                    operator_id=#{operatorId},create_time=NOW(3)
            """)
    int upsert(@Param("userId") long userId, @Param("expiresAt") LocalDateTime expiresAt,
               @Param("reason") String reason, @Param("operatorId") long operatorId);

    @Delete("DELETE FROM tb_community_user_mute WHERE user_id=#{userId}")
    int delete(@Param("userId") long userId);
}
