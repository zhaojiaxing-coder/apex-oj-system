package com.apexcode.friend.learning;

import com.apexcode.friend.learning.mapper.LearningCollectionMapper;
import com.apexcode.friend.message.mapper.UserMessageMapper;
import com.apexcode.friend.submission.mapper.SubmissionMapper;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

class FriendMapperTest {
    @Test
    void friendCanRegisterAllDynamicQueriesAlongsideCollections() {
        Configuration configuration = new Configuration();
        configuration.addMapper(UserMessageMapper.class);
        configuration.addMapper(SubmissionMapper.class);
        configuration.addMapper(LearningCollectionMapper.class);
    }
}
