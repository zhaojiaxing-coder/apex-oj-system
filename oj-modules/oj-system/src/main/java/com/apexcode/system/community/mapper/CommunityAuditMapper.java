package com.apexcode.system.community.mapper;

import com.apexcode.system.community.model.CommunityModerationModels.AuditLogView;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface CommunityAuditMapper {
    @Select("""
            <script>
            SELECT l.log_id AS logId,l.operator_id AS operatorId,u.user_account AS operatorName,
                   l.action_type AS actionType,l.target_type AS targetType,l.target_id AS targetId,
                   l.report_id AS reportId,l.reason,l.create_time AS createTime
            FROM tb_community_moderation_log l LEFT JOIN tb_sys_user u ON u.user_id=l.operator_id
            <where>
              <if test="targetType != null">l.target_type=#{targetType}</if>
              <if test="targetId != null">AND l.target_id=#{targetId}</if>
            </where>
            ORDER BY l.create_time DESC,l.log_id DESC LIMIT #{offset},#{pageSize}
            </script>
            """)
    List<AuditLogView> list(@Param("targetType") String targetType, @Param("targetId") Long targetId,
                            @Param("offset") long offset, @Param("pageSize") int pageSize);

    @Select("""
            <script>
            SELECT COUNT(*) FROM tb_community_moderation_log
            <where>
              <if test="targetType != null">target_type=#{targetType}</if>
              <if test="targetId != null">AND target_id=#{targetId}</if>
            </where>
            </script>
            """)
    long count(@Param("targetType") String targetType, @Param("targetId") Long targetId);

    @Insert("""
            INSERT INTO tb_community_moderation_log(log_id,operator_id,action_type,target_type,target_id,report_id,reason)
            VALUES(#{logId},#{operatorId},#{actionType},#{targetType},#{targetId},#{reportId},#{reason})
            """)
    int insert(@Param("logId") long logId, @Param("operatorId") long operatorId,
               @Param("actionType") String actionType, @Param("targetType") String targetType,
               @Param("targetId") long targetId, @Param("reportId") Long reportId,
               @Param("reason") String reason);
}
