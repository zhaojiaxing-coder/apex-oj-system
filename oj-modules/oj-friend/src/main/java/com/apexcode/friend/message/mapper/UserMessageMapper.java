package com.apexcode.friend.message.mapper;

import com.apexcode.friend.message.model.InboxRequests.UserMessageQueryDTO;
import com.apexcode.friend.message.model.UserMessageVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface UserMessageMapper {
    @Select("<script>SELECT m.message_id AS messageId, t.message_title AS messageTitle, " +
            "t.message_content AS messageContent, m.create_time AS createTime, " +
            "(m.read_time IS NOT NULL) AS `read` FROM tb_message m " +
            "JOIN tb_message_text t ON t.text_id=m.text_id WHERE m.rec_id=#{userId} " +
            "<choose><when test='query.deleted == true'> AND m.deleted_time IS NOT NULL </when><otherwise> AND m.deleted_time IS NULL </otherwise></choose> " +
            "<if test='query.read != null'> AND ((m.read_time IS NOT NULL) = #{query.read}) </if> " +
            "<if test='query.keyword != null and query.keyword != &apos;&apos;'> AND (t.message_title LIKE CONCAT('%',#{query.keyword},'%') OR t.message_content LIKE CONCAT('%',#{query.keyword},'%')) </if> " +
            "<if test='query.from != null'> AND m.create_time &gt;= #{query.from} </if> " +
            "<if test='query.to != null'> AND m.create_time &lt; DATE_ADD(#{query.to}, INTERVAL 1 DAY) </if> " +
            "ORDER BY m.create_time DESC, m.message_id DESC</script>")
    List<UserMessageVO> selectInbox(@Param("userId") Long userId, @Param("query") UserMessageQueryDTO query);

    @Select("SELECT COUNT(*) FROM tb_message WHERE rec_id=#{userId} AND read_time IS NULL AND deleted_time IS NULL")
    long countUnread(@Param("userId") Long userId);

    @Update("UPDATE tb_message SET read_time=NOW(3) WHERE rec_id=#{userId} AND message_id=#{messageId} AND read_time IS NULL AND deleted_time IS NULL")
    int markRead(@Param("userId") Long userId, @Param("messageId") Long messageId);

    @Update("UPDATE tb_message SET read_time=NOW(3) WHERE rec_id=#{userId} AND read_time IS NULL AND deleted_time IS NULL")
    int markAllRead(@Param("userId") Long userId);

    @Update("UPDATE tb_message SET deleted_time=NOW(3) WHERE rec_id=#{userId} AND message_id=#{messageId} AND deleted_time IS NULL")
    int deleteForUser(@Param("userId") Long userId, @Param("messageId") Long messageId);

    @Update("UPDATE tb_message SET deleted_time=NOW(3) WHERE rec_id=#{userId} AND deleted_time IS NULL")
    int deleteAllForUser(@Param("userId") Long userId);

    @Update("UPDATE tb_message SET deleted_time=NULL WHERE rec_id=#{userId} AND message_id=#{messageId} AND deleted_time IS NOT NULL")
    int restoreForUser(@Param("userId") Long userId, @Param("messageId") Long messageId);

    @org.apache.ibatis.annotations.Update("<script>UPDATE tb_message SET read_time=NOW(3) " +
            "WHERE rec_id=#{userId} AND read_time IS NULL AND deleted_time IS NULL AND message_id IN " +
            "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    int markBatchRead(@Param("userId") Long userId, @Param("ids") List<Long> ids);

    @org.apache.ibatis.annotations.Update("<script>UPDATE tb_message SET deleted_time=NOW(3) " +
            "WHERE rec_id=#{userId} AND deleted_time IS NULL AND message_id IN " +
            "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    int deleteBatchForUser(@Param("userId") Long userId, @Param("ids") List<Long> ids);

    @org.apache.ibatis.annotations.Update("<script>UPDATE tb_message SET deleted_time=NULL " +
            "WHERE rec_id=#{userId} AND deleted_time IS NOT NULL AND message_id IN " +
            "<foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    int restoreBatchForUser(@Param("userId") Long userId, @Param("ids") List<Long> ids);

    @Select("SELECT m.message_id AS messageId, t.message_title AS messageTitle, " +
            "t.message_content AS messageContent, m.create_time AS createTime, " +
            "(m.read_time IS NOT NULL) AS `read` FROM tb_message m " +
            "JOIN tb_message_text t ON t.text_id=m.text_id " +
            "WHERE m.rec_id=#{userId} AND m.message_id=#{messageId} AND m.deleted_time IS NULL LIMIT 1")
    UserMessageVO selectDetail(@Param("userId") Long userId, @Param("messageId") Long messageId);

    @Update("UPDATE tb_message SET read_time=NOW(3) WHERE rec_id=#{userId} AND message_id=#{messageId} " +
            "AND read_time IS NULL AND deleted_time IS NULL")
    int markDetailRead(@Param("userId") Long userId, @Param("messageId") Long messageId);
}
