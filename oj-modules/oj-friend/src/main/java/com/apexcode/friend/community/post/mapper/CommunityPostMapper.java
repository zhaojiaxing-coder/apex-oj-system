package com.apexcode.friend.community.post.mapper;

import com.apexcode.common.core.community.CommunityVocabulary.Category;
import com.apexcode.common.core.community.CommunityVocabulary.PostType;
import com.apexcode.common.security.community.CommunityInput.Tag;
import com.apexcode.friend.community.post.model.CommunityPostModels.Detail;
import com.apexcode.friend.community.post.model.CommunityPostModels.Filter;
import com.apexcode.friend.community.post.model.CommunityPostModels.Summary;
import org.apache.ibatis.annotations.*;

import java.util.List;

public interface CommunityPostMapper {
    // 所有入口（包括收藏、订阅、写前锁定）共用同一条可见性谓词。
    String VISIBLE = """
            FROM tb_community_post p LEFT JOIN tb_exam e ON e.exam_id=p.exam_id
            WHERE p.post_status='VISIBLE' AND (
                (p.post_type='DISCUSSION' AND p.exam_id IS NULL)
                OR (p.post_type='CONTEST_REVIEW' AND e.status=#{published} AND NOW(3)>=e.end_time))
            """;
    String FILTER = """
            <if test="q.mine">AND p.author_id=#{uid}</if>
            <if test="q.favorites">AND EXISTS(SELECT 1 FROM tb_community_post_favorite f
                    WHERE f.post_id=p.post_id AND f.user_id=#{uid})</if>
            <if test="q.subscribed">AND EXISTS(SELECT 1 FROM tb_community_post_subscription s
                    WHERE s.post_id=p.post_id AND s.user_id=#{uid})</if>
            <if test="q.category != null">AND p.category=#{q.category}</if>
            <if test="q.examId != null">AND p.exam_id=#{q.examId}</if>
            <if test="q.keyword != null">
                AND (LOCATE(#{q.keyword},p.title)>0 OR LOCATE(#{q.keyword},p.content)>0)
            </if>
            <if test="q.tagKey != null">AND EXISTS(SELECT 1 FROM tb_community_post_tag t
                    WHERE t.post_id=p.post_id AND t.tag_key=#{q.tagKey})</if>
            """;
    String SUMMARY = """
            SELECT p.post_id AS postId,p.author_id AS authorId,u.nick_name AS authorName,u.head_image AS authorAvatar,
                   p.post_type AS type,p.category,p.exam_id AS examId,p.examTitle,p.title,
                   LEFT(p.content,280) AS contentPreview,p.is_locked AS locked,p.is_pinned AS pinned,
                   p.is_featured AS featured,p.create_time AS createTime,
                   (SELECT COUNT(*) FROM tb_community_post_like l WHERE l.post_id=p.post_id) AS likeCount,
                   (SELECT COUNT(*) FROM tb_community_post_favorite f WHERE f.post_id=p.post_id) AS favoriteCount,
                   (SELECT COUNT(*) FROM tb_community_comment c WHERE c.post_id=p.post_id
                        AND c.comment_status='VISIBLE') AS commentCount,
                   EXISTS(SELECT 1 FROM tb_community_post_like l WHERE l.post_id=p.post_id AND l.user_id=#{uid}) AS liked,
                   EXISTS(SELECT 1 FROM tb_community_post_favorite f WHERE f.post_id=p.post_id AND f.user_id=#{uid}) AS favorited,
                   EXISTS(SELECT 1 FROM tb_community_post_subscription s WHERE s.post_id=p.post_id AND s.user_id=#{uid}) AS subscribed
            """;
    String PAGE = " FROM (SELECT p.*,e.title AS examTitle ";
    String AUTHOR = " ) p LEFT JOIN tb_user u ON u.user_id=p.author_id ";
    // 仅订阅页取最新可见评论。隐藏或删除评论后活动时间随查询回退，不保留泄露痕迹的缓存。
    String ACTIVITY = """
            <if test="q.subscribed">
              ,COALESCE((SELECT c.create_time FROM tb_community_comment c
                 WHERE c.post_id=p.post_id AND c.comment_status='VISIBLE'
                 ORDER BY c.create_time DESC LIMIT 1),p.create_time) AS lastActivityTime
            </if>
            """;
    String ORDER = """
            <choose>
              <when test="q.subscribed">ORDER BY lastActivityTime DESC,p.post_id DESC</when>
              <otherwise>ORDER BY p.is_pinned DESC,p.is_featured DESC,p.create_time DESC,p.post_id DESC</otherwise>
            </choose>
            """;

    @Select("<script>SELECT COUNT(*) " + VISIBLE + FILTER + "</script>")
    long countPosts(@Param("uid") long uid, @Param("q") Filter filter, @Param("published") int published);

    @Select("<script>" + SUMMARY + "<if test='q.subscribed'>,p.lastActivityTime</if>"
            + PAGE + ACTIVITY + VISIBLE + FILTER + ORDER
            + " LIMIT #{offset},#{size}" + AUTHOR + ORDER + "</script>")
    List<Summary> listPosts(@Param("uid") long uid, @Param("q") Filter filter,
                            @Param("offset") long offset, @Param("size") int size, @Param("published") int published);

    @Select(SUMMARY + ",p.content,p.post_status AS status,p.update_time AS updateTime"
            + PAGE + VISIBLE + " AND p.post_id=#{postId}" + AUTHOR)
    Detail selectVisiblePost(@Param("postId") long postId, @Param("uid") long uid, @Param("published") int published);

    @Select("SELECT p.post_id " + VISIBLE + " AND p.post_id=#{postId}")
    Long visibleId(@Param("postId") long postId, @Param("published") int published);

    @Select("SELECT p.post_id AS postId,p.author_id AS authorId,p.is_locked AS locked "
            + VISIBLE + " AND p.post_id=#{postId} FOR UPDATE")
    Detail lockVisiblePost(@Param("postId") long postId, @Param("published") int published);

    @Insert("""
            INSERT INTO tb_community_post(post_id,author_id,post_type,category,exam_id,title,content,post_status)
            VALUES(#{postId},#{authorId},#{type},#{category},#{examId},#{title},#{content},'VISIBLE')
            """)
    int insertPost(@Param("postId") long postId, @Param("authorId") long authorId,
                   @Param("type") PostType type, @Param("category") Category category,
                   @Param("examId") Long examId, @Param("title") String title, @Param("content") String content);

    @Update("""
            UPDATE tb_community_post SET category=#{category},title=#{title},content=#{content},update_time=NOW(3)
            WHERE post_id=#{postId} AND author_id=#{authorId} AND post_status='VISIBLE' AND is_locked=0
            """)
    int editOwnedPost(@Param("postId") long postId, @Param("authorId") long authorId,
                      @Param("category") Category category, @Param("title") String title, @Param("content") String content);

    @Update("""
            UPDATE tb_community_post SET post_status='DELETED'
            WHERE post_id=#{postId} AND author_id=#{authorId} AND post_status='VISIBLE'
            """)
    int deleteOwnedPost(@Param("postId") long postId, @Param("authorId") long authorId);

    @Insert("""
            <script>
            INSERT INTO tb_community_post_tag(post_id,tag_key,tag_name)
            VALUES <foreach collection="tags" item="tag" separator=",">
              (#{postId},#{tag.key},#{tag.name})
            </foreach>
            </script>
            """)
    int insertTags(@Param("postId") long postId, @Param("tags") List<Tag> tags);

    @Delete("DELETE FROM tb_community_post_tag WHERE post_id=#{postId}")
    int deleteTags(long postId);

    @Select("""
            <script>
            SELECT post_id AS postId,tag_name AS tagName FROM tb_community_post_tag
            WHERE post_id IN <foreach collection="postIds" item="id" open="(" separator="," close=")">#{id}</foreach>
            ORDER BY tag_key
            </script>
            """)
    List<PostTagRow> selectTags(@Param("postIds") List<Long> postIds);

    record PostTagRow(long postId, String tagName) {}
}
