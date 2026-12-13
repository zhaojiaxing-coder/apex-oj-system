package com.apexcode.friend.community.interaction.mapper;

import com.apexcode.friend.community.interaction.model.CommunityInteractionModels.ReportReceipt;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface CommunityInteractionMapper {
    @Insert("INSERT IGNORE INTO tb_community_post_like(post_id,user_id) VALUES(#{postId},#{userId})")
    int like(@Param("postId") long postId, @Param("userId") long userId);

    @Delete("DELETE FROM tb_community_post_like WHERE post_id=#{postId} AND user_id=#{userId}")
    int unlike(@Param("postId") long postId, @Param("userId") long userId);

    @Insert("INSERT IGNORE INTO tb_community_post_favorite(post_id,user_id) VALUES(#{postId},#{userId})")
    int favorite(@Param("postId") long postId, @Param("userId") long userId);

    @Delete("DELETE FROM tb_community_post_favorite WHERE post_id=#{postId} AND user_id=#{userId}")
    int unfavorite(@Param("postId") long postId, @Param("userId") long userId);

    @Insert("INSERT IGNORE INTO tb_community_post_subscription(post_id,user_id) VALUES(#{postId},#{userId})")
    int subscribe(@Param("postId") long postId, @Param("userId") long userId);

    @Delete("DELETE FROM tb_community_post_subscription WHERE post_id=#{postId} AND user_id=#{userId}")
    int unsubscribe(@Param("postId") long postId, @Param("userId") long userId);

    @Select("SELECT COUNT(*) FROM tb_community_report WHERE reporter_id=#{reporterId}")
    long countOwnReports(long reporterId);

    @Select("""
            SELECT report_id AS reportId,target_type AS targetType,target_id AS targetId,
                   reason_type AS reason,report_status AS status,create_time AS createTime,resolve_time AS resolveTime
            FROM tb_community_report WHERE reporter_id=#{reporterId}
            ORDER BY create_time DESC,report_id DESC LIMIT #{offset},#{size}
            """)
    List<ReportReceipt> listOwnReports(@Param("reporterId") long reporterId,
                                      @Param("offset") long offset, @Param("size") int size);

    @Insert("""
            INSERT INTO tb_community_report(report_id,reporter_id,target_type,target_id,reason_type,description,report_status)
            VALUES(#{reportId},#{reporterId},#{targetType},#{targetId},#{reasonType},#{description},#{pendingStatus})
            """)
    int insertReport(@Param("reportId") long reportId, @Param("reporterId") long reporterId,
                     @Param("targetType") String targetType, @Param("targetId") long targetId,
                     @Param("reasonType") String reasonType, @Param("description") String description,
                     @Param("pendingStatus") String pendingStatus);

    @Select("""
            SELECT r.report_id FROM tb_community_report r
            WHERE r.reporter_id=#{reporterId} AND r.target_type=#{targetType} AND r.pending_target=#{targetId}
            """)
    Long selectExistingReport(@Param("reporterId") long reporterId, @Param("targetType") String targetType,
                              @Param("targetId") long targetId);
}
