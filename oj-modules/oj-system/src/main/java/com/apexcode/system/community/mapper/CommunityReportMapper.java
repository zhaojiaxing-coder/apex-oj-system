package com.apexcode.system.community.mapper;

import com.apexcode.system.community.model.CommunityModerationModels.ReportView;
import com.apexcode.system.community.model.CommunityModerationRecords.ReportRecord;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface CommunityReportMapper {
    @Select("""
            SELECT r.report_id AS reportId,r.reporter_id AS reporterId,reporter.nick_name AS reporterName,
                   r.target_type AS targetType,r.target_id AS targetId,
                   COALESCE((SELECT CONCAT(p.title,' ',p.content)
                             FROM tb_community_post p WHERE r.target_type=#{postType} AND p.post_id=r.target_id),
                            (SELECT c.content
                             FROM tb_community_comment c WHERE r.target_type=#{commentType} AND c.comment_id=r.target_id),
                            '内容已不可用') AS targetPreview,
                   r.reason_type AS reasonType,r.description,r.report_status AS status,r.create_time AS createTime
            FROM tb_community_report r LEFT JOIN tb_user reporter ON reporter.user_id=r.reporter_id
            WHERE r.report_status=#{pendingStatus}
            ORDER BY r.create_time,r.report_id LIMIT #{offset},#{pageSize}
            """)
    List<ReportView> listPending(@Param("postType") String postType,
                                 @Param("commentType") String commentType,
                                 @Param("pendingStatus") String pendingStatus,
                                 @Param("offset") long offset, @Param("pageSize") int pageSize);

    @Select("SELECT COUNT(*) FROM tb_community_report WHERE report_status=#{pendingStatus}")
    long countPending(@Param("pendingStatus") String pendingStatus);

    @Select("""
            SELECT report_id AS reportId,reporter_id AS reporterId,target_type AS targetType,target_id AS targetId,
                   report_status AS status
            FROM tb_community_report WHERE report_id=#{reportId} FOR UPDATE
            """)
    ReportRecord lock(@Param("reportId") long reportId);

    @Update("""
            UPDATE tb_community_report SET report_status=#{newStatus},resolution_reason=#{reason},
                   resolver_id=#{resolverId},resolve_time=NOW(3)
            WHERE report_id=#{reportId} AND report_status=#{pendingStatus}
            """)
    int resolve(@Param("reportId") long reportId, @Param("newStatus") String newStatus,
                @Param("reason") String reason, @Param("resolverId") long resolverId,
                @Param("pendingStatus") String pendingStatus);
}
