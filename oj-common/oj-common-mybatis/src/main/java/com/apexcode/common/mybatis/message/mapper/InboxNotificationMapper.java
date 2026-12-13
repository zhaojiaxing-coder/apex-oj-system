package com.apexcode.common.mybatis.message.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/** 复用既有收件箱存储的最小写入接口，不改变消息读取协议。 */
public interface InboxNotificationMapper {
    @Insert("""
            INSERT INTO tb_message_text(text_id,message_title,message_content,create_by,create_time)
            VALUES(#{textId},#{title},#{content},#{creatorId},NOW(3))
            """)
    int insertText(@Param("textId") long textId, @Param("title") String title,
                   @Param("content") String content, @Param("creatorId") long creatorId);

    @Insert("""
            <script>
            INSERT INTO tb_message(message_id,text_id,send_id,rec_id,create_by,create_time)
            VALUES
            <foreach collection="deliveries" item="delivery" separator=",">
              (#{delivery.messageId},#{delivery.textId},#{delivery.senderId},#{delivery.recipientId},
               #{delivery.creatorId},NOW(3))
            </foreach>
            </script>
            """)
    int insertDeliveries(@Param("deliveries") List<Delivery> deliveries);

    record Delivery(long messageId, long textId, long senderId, long recipientId, long creatorId) {}
}
