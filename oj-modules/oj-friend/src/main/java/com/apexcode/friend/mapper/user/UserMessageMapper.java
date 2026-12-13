package com.apexcode.friend.mapper.user;

import com.apexcode.friend.domain.user.vo.UserMessageVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import java.util.List;

public interface UserMessageMapper {
    @Select("<script>SELECT m.message_id AS messageId, t.message_title AS messageTitle, " +
            "t.message_content AS messageContent, m.create_time AS createTime, " +
            "(m.read_time IS NOT NULL) AS read FROM tb_message m " +
            "JOIN tb_message_text t ON t.text_id=m.text_id WHERE m.rec_id=#{userId} AND m.deleted_time IS NULL " +
            "<if test='readStatus != null'> AND ((m.read_time IS NOT NULL) = #{readStatus}) </if> " +
            "ORDER BY m.create_time DESC, m.message_id DESC</script>")
    List<UserMessageVO> selectInbox(@Param("userId") Long userId, @Param("readStatus") Boolean readStatus);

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
}
