package com.apexcode.friend.learning;

import com.apexcode.friend.mapper.learning.LearningCollectionMapper;
import com.apexcode.friend.mapper.user.UserMessageMapper;
import com.apexcode.friend.mapper.user.UserSubmitMapper;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

class FriendMapperTest {
    @Test
    void friendCanRegisterAllDynamicQueriesAlongsideCollections() {
        Configuration configuration = new Configuration();
        configuration.addMapper(UserMessageMapper.class);
        configuration.addMapper(UserSubmitMapper.class);
        configuration.addMapper(LearningCollectionMapper.class);
    }
}
