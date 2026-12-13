package com.apexcode.friend.mapper.user;

import com.apexcode.friend.domain.user.vo.UserMessageVO;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import java.util.List;

public interface UserMessageMapper {
    @Select("SELECT m.message_id AS messageId, t.message_title AS messageTitle, " +
            "t.message_content AS messageContent, m.create_time AS createTime " +
            "FROM tb_message m JOIN tb_message_text t ON t.text_id=m.text_id " +
            "WHERE m.rec_id=#{userId} ORDER BY m.create_time DESC, m.message_id DESC")
    List<UserMessageVO> selectInbox(@Param("userId") Long userId);
}
