package com.apexcode.system.learning.mapper;

import com.apexcode.system.learning.model.CollectionAdminView;
import com.apexcode.system.learning.model.SaveCollectionRequest;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface CollectionAdminMapper {
    String SUMMARY = """
            SELECT c.collection_id AS collectionId, c.title, c.description,
                   c.publish_status AS publishStatus, c.sort_order AS sortOrder,
                   (SELECT COUNT(*) FROM tb_learning_collection_item i
                    WHERE i.collection_id=c.collection_id) AS questionCount
            FROM tb_learning_collection c
            """;

    @Select(SUMMARY + " ORDER BY c.sort_order,c.collection_id LIMIT #{offset},#{size}")
    List<CollectionAdminView> list(@Param("offset") long offset, @Param("size") int size);

    @Select("SELECT COUNT(*) FROM tb_learning_collection")
    long count();

    @Select(SUMMARY + " WHERE c.collection_id=#{id}")
    CollectionAdminView detail(long id);

    @Select("SELECT publish_status FROM tb_learning_collection WHERE collection_id=#{id} FOR UPDATE")
    Integer lockStatus(long id);

    @Select("SELECT question_id FROM tb_learning_collection_item WHERE collection_id=#{id} ORDER BY sort_order")
    List<String> questionIds(long id);

    @Select("""
            <script>SELECT question_id FROM tb_question WHERE question_id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
            ORDER BY question_id FOR SHARE</script>
            """)
    List<Long> lockQuestions(@Param("ids") List<Long> ids);

    @Insert("""
            INSERT INTO tb_learning_collection(collection_id,title,description,sort_order,create_by)
            VALUES(#{id},#{d.title},#{d.description},#{d.sortOrder},#{userId})
            """)
    void create(@Param("id") long id, @Param("d") SaveCollectionRequest draft, @Param("userId") long userId);

    @Update("""
            UPDATE tb_learning_collection SET title=#{title},description=#{description},sort_order=#{sortOrder}
            WHERE collection_id=#{collectionId}
            """)
    void edit(SaveCollectionRequest draft);

    @Update("UPDATE tb_learning_collection SET publish_status=#{status} WHERE collection_id=#{id}")
    void publish(@Param("id") long id, @Param("status") int status);

    @Delete("DELETE FROM tb_learning_collection_item WHERE collection_id=#{id}")
    void clearItems(long id);

    record Item(long itemId, long questionId) {}

    @Insert("""
            <script>INSERT INTO tb_learning_collection_item(item_id,collection_id,question_id,sort_order) VALUES
            <foreach collection="items" item="item" index="i" separator=",">
            (#{item.itemId},#{id},#{item.questionId},#{i})
            </foreach></script>
            """)
    void addItems(@Param("id") long id, @Param("items") List<Item> items);
}
