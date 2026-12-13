package com.apexcode.friend.community;

import com.apexcode.common.core.community.CommunityVocabulary.PostListScope;
import com.apexcode.common.mybatis.message.mapper.InboxNotificationMapper;
import com.apexcode.friend.community.comment.mapper.CommunityCommentMapper;
import com.apexcode.friend.community.interaction.mapper.CommunityInteractionMapper;
import com.apexcode.friend.community.post.mapper.CommunityPostMapper;
import com.apexcode.friend.community.post.model.CommunityPostModels.Filter;
import com.apexcode.friend.community.question.mapper.CommunityQuestionMapper;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

class CommunityMapperTest {
    @Test
    void allCommunitySqlAnnotationsRegisterAndPublicPostSqlCarriesContestGate() {
        Configuration configuration = new Configuration();
        configuration.addMapper(CommunityPostMapper.class);
        configuration.addMapper(CommunityCommentMapper.class);
        configuration.addMapper(CommunityInteractionMapper.class);
        configuration.addMapper(CommunityQuestionMapper.class);
        configuration.addMapper(InboxNotificationMapper.class);

        for (var scope : PostListScope.values()) {
            var filter = new Filter(scope, null, null, "%", "graph");
            var params = Map.of("uid", 9L, "q", filter, "offset", 0L, "size", 20, "postId", 7L);
            for (String name : List.of("countPosts", "listPosts", "selectVisiblePost", "lockVisiblePost", "visibleId")) {
                String sql = configuration.getMappedStatement(CommunityPostMapper.class.getName() + "." + name)
                        .getBoundSql(params).getSql();
                assertTrue(sql.contains("NOW(3)>=e.end_time") && sql.contains("p.post_status='VISIBLE'"), sql);
            }
        }
        assertTrue(configuration.hasStatement(CommunityQuestionMapper.class.getName() + ".listClarifications"));
    }

    @Test
    void mapperCanBatchExistingInboxDeliveries() {
        Configuration configuration = new Configuration();
        configuration.addMapper(InboxNotificationMapper.class);
        var deliveries = List.of(new InboxNotificationMapper.Delivery(1, 2, 3, 4, 3));
        Map<String, Object> params = Map.of("deliveries", deliveries);
        String sql = configuration.getMappedStatement(InboxNotificationMapper.class.getName() + ".insertDeliveries")
                .getBoundSql(params).getSql();
        assertTrue(sql.contains("INSERT INTO tb_message"));
    }
}
