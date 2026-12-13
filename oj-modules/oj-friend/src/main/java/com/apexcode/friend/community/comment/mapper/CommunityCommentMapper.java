package com.apexcode.friend.community.comment.mapper;

import com.apexcode.friend.community.comment.model.CommunityCommentModels.CommentView;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface CommunityCommentMapper {
    @Select("""
            SELECT author_id FROM tb_community_comment
            WHERE comment_id=#{commentId} AND post_id=#{postId} AND comment_status=#{visibleStatus}
            FOR SHARE
            """)
    Long lockVisibleParent(@Param("commentId") long commentId, @Param("postId") long postId,
                           @Param("visibleStatus") String visibleStatus);

    @Select("""
            SELECT comment_status FROM tb_community_comment
            WHERE comment_id=#{commentId} AND post_id=#{postId}
            """)
    String selectThreadParentStatus(@Param("commentId") long commentId, @Param("postId") long postId);

    @Insert("""
            INSERT INTO tb_community_comment(comment_id,post_id,parent_comment_id,author_id,content,comment_status)
            VALUES(#{commentId},#{postId},#{parentId},#{authorId},#{content},#{visibleStatus})
            """)
    int insert(@Param("commentId") long commentId, @Param("postId") long postId,
               @Param("parentId") Long parentId, @Param("authorId") long authorId,
               @Param("content") String content, @Param("visibleStatus") String visibleStatus);

    // 隐藏和删除只保留楼层占位，子回复仍然可导航。分页总数按同一条件计算。
    String THREAD = """
            FROM tb_community_comment c
            WHERE c.post_id=#{postId} AND c.parent_comment_id <=> #{parentId}
            """;

    @Select("SELECT COUNT(*) " + THREAD)
    long count(@Param("postId") long postId, @Param("parentId") Long parentId);

    @Select("""
            SELECT c.comment_id AS commentId,c.parent_comment_id AS parentCommentId,
                   IF(c.comment_status='VISIBLE',c.author_id,NULL) AS authorId,
                   IF(c.comment_status='VISIBLE',u.nick_name,NULL) AS authorName,
                   IF(c.comment_status='VISIBLE',u.head_image,NULL) AS authorAvatar,
                   IF(c.comment_status='VISIBLE',c.content,NULL) AS content,c.comment_status AS status,
                   c.create_time AS createTime,
                   (SELECT COUNT(*) FROM tb_community_comment r WHERE r.post_id=c.post_id
                     AND r.parent_comment_id=c.comment_id) AS replyCount
            FROM (SELECT c.*
            """ + THREAD + """
                  ORDER BY c.create_time,c.comment_id LIMIT #{offset},#{pageSize}) c
            LEFT JOIN tb_user u ON u.user_id=c.author_id
            ORDER BY c.create_time,c.comment_id
            """)
    List<CommentView> list(@Param("postId") long postId, @Param("parentId") Long parentId,
                           @Param("offset") long offset, @Param("pageSize") int pageSize);

    @Update("""
            UPDATE tb_community_comment SET comment_status=#{deletedStatus}
            WHERE comment_id=#{commentId} AND post_id=#{postId} AND author_id=#{authorId}
              AND comment_status=#{visibleStatus}
            """)
    int deleteOwned(@Param("commentId") long commentId, @Param("postId") long postId,
                    @Param("authorId") long authorId, @Param("visibleStatus") String visibleStatus,
                    @Param("deletedStatus") String deletedStatus);

    @Select("""
            SELECT comment_id AS targetId,post_id AS postId,author_id AS authorId
            FROM tb_community_comment WHERE comment_id=#{commentId} AND comment_status=#{visibleStatus}
            """)
    ReportTarget selectReportTarget(@Param("commentId") long commentId, @Param("visibleStatus") String visibleStatus);

    record ReportTarget(long targetId, long postId, long authorId) {}
}
