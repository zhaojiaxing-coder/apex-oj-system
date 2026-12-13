package com.apexcode.friend.learning.mapper;

import com.apexcode.friend.learning.model.CollectionView;
import com.apexcode.friend.learning.model.UpdateProgressRequest;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface LearningCollectionMapper {
    String BASE = """
            FROM tb_learning_collection c
            LEFT JOIN tb_user_collection m ON m.collection_id=c.collection_id AND m.user_id=#{uid}
            """;

    // 先分页，再统计页内题单。退出后保留的进度只能在重新加入后读取。
    String SUMMARY = """
            SELECT page.collection_id AS collectionId, page.title, page.description,
                   page.publish_status AS publishStatus, page.sort_order AS sortOrder, page.join_time AS joinTime,
                   COUNT(i.question_id) AS questionCount,
                   COUNT(CASE WHEN p.progress_status=2 THEN 1 END) AS completedCount,
                   COUNT(CASE WHEN p.progress_status=1 THEN 1 END) AS inProgressCount
            FROM (SELECT c.*,m.user_id,m.join_time
            """;
    String TOTALS = """
            ) page
            LEFT JOIN tb_learning_collection_item i ON i.collection_id=page.collection_id
            LEFT JOIN tb_user_collection_progress p ON p.user_id=page.user_id
                 AND p.collection_id=i.collection_id AND p.question_id=i.question_id
            GROUP BY page.collection_id,page.title,page.description,page.publish_status,page.sort_order,page.join_time
            """;
    String FILTER = """
            <choose>
              <when test="mine">WHERE m.user_id IS NOT NULL</when>
              <otherwise>WHERE c.publish_status=1</otherwise>
            </choose>
            """;

    @Select("<script>SELECT COUNT(*) " + BASE + FILTER + "</script>")
    long count(@Param("uid") long uid, @Param("mine") boolean mine);

    @Select("<script>" + SUMMARY + BASE + FILTER + """
            <if test="mine"> ORDER BY m.join_time DESC,c.collection_id DESC </if>
            <if test="!mine"> ORDER BY c.sort_order,c.collection_id </if>
            LIMIT #{offset},#{size}
            """ + TOTALS + """
            <if test="mine"> ORDER BY page.join_time DESC,page.collection_id DESC </if>
            <if test="!mine"> ORDER BY page.sort_order,page.collection_id </if>
            </script>
            """)
    List<CollectionView> list(@Param("uid") long uid, @Param("mine") boolean mine,
                              @Param("offset") long offset, @Param("size") int size);

    @Select(SUMMARY + BASE + """
            WHERE c.collection_id=#{cid} AND (c.publish_status=1 OR m.user_id IS NOT NULL)
            """ + TOTALS)
    CollectionView detail(@Param("uid") long uid, @Param("cid") long cid);

    @Select("""
            SELECT q.question_id AS questionId, q.title, q.difficulty, i.sort_order AS sortOrder,
                   COALESCE(p.progress_status,0) AS status,p.completed_time AS completedTime
            FROM tb_learning_collection_item i
            JOIN tb_question q ON q.question_id=i.question_id
            LEFT JOIN tb_user_collection m ON m.user_id=#{uid} AND m.collection_id=i.collection_id
            LEFT JOIN tb_user_collection_progress p ON p.user_id=m.user_id
                 AND p.collection_id=i.collection_id AND p.question_id=i.question_id
            WHERE i.collection_id=#{cid} ORDER BY i.sort_order
            """)
    List<CollectionView.Item> items(@Param("uid") long uid, @Param("cid") long cid);

    @Select("SELECT publish_status FROM tb_learning_collection WHERE collection_id=#{cid} FOR SHARE")
    Integer lockStatus(long cid);

    @Select("SELECT user_id FROM tb_user_collection WHERE user_id=#{uid} AND collection_id=#{cid} FOR UPDATE")
    Long lockMembership(@Param("uid") long uid, @Param("cid") long cid);

    @Insert("""
            INSERT INTO tb_user_collection(user_id,collection_id) VALUES(#{uid},#{cid})
            ON DUPLICATE KEY UPDATE join_time=join_time
            """)
    void join(@Param("uid") long uid, @Param("cid") long cid);

    @Delete("DELETE FROM tb_user_collection WHERE user_id=#{uid} AND collection_id=#{cid}")
    void leave(@Param("uid") long uid, @Param("cid") long cid);

    @Select("""
            SELECT EXISTS(SELECT 1 FROM tb_learning_collection_item
                          WHERE collection_id=#{cid} AND question_id=#{qid})
            """)
    boolean hasItem(@Param("cid") long cid, @Param("qid") long qid);

    @Insert("""
            INSERT INTO tb_user_collection_progress(user_id,collection_id,question_id,progress_status,completed_time)
            VALUES(#{uid},#{d.collectionId},#{d.questionId},#{d.status},IF(#{d.status}=2,NOW(3),NULL))
            ON DUPLICATE KEY UPDATE
              completed_time=IF(#{d.status}=2,COALESCE(completed_time,NOW(3)),NULL),
              progress_status=#{d.status}
            """)
    void setProgress(@Param("uid") long uid, @Param("d") UpdateProgressRequest change);
}
