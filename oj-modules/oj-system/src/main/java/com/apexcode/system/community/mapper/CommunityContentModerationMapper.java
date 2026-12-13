package com.apexcode.system.community.mapper;

import com.apexcode.system.community.model.CommunityModerationRecords.CommentRecord;
import com.apexcode.system.community.model.CommunityModerationRecords.PostRecord;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface CommunityContentModerationMapper {
    @Select("""
            SELECT post_id AS postId,author_id AS authorId,is_locked AS locked,is_pinned AS pinned,
                   is_featured AS featured,post_status AS status
            FROM tb_community_post WHERE post_id=#{postId} FOR UPDATE
            """)
    PostRecord lockPost(@Param("postId") long postId);

    @Update("""
            UPDATE tb_community_post SET post_status=#{status},is_locked=#{locked},
                   is_pinned=#{pinned},is_featured=#{featured}
            WHERE post_id=#{postId} AND post_status=#{expectedStatus}
            """)
    int updatePost(@Param("postId") long postId, @Param("status") String status,
                   @Param("locked") boolean locked, @Param("pinned") boolean pinned,
                   @Param("featured") boolean featured, @Param("expectedStatus") String expectedStatus);

    @Select("""
            SELECT comment_id AS commentId,author_id AS authorId,comment_status AS status
            FROM tb_community_comment WHERE comment_id=#{commentId} FOR UPDATE
            """)
    CommentRecord lockComment(@Param("commentId") long commentId);

    @Update("""
            UPDATE tb_community_comment SET comment_status=#{newStatus}
            WHERE comment_id=#{commentId} AND comment_status=#{expectedStatus}
            """)
    int updateComment(@Param("commentId") long commentId, @Param("newStatus") String newStatus,
                      @Param("expectedStatus") String expectedStatus);
}
