package com.apexcode.system.community;

import com.apexcode.system.community.mapper.CommunityAuditMapper;
import com.apexcode.system.community.mapper.CommunityContentModerationMapper;
import com.apexcode.system.community.mapper.CommunityMuteMapper;
import com.apexcode.system.community.mapper.CommunityQuestionAdminMapper;
import com.apexcode.system.community.mapper.CommunityReportMapper;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.assertTrue;

class CommunityModerationMapperTest {
    @Test
    void moderationDynamicQueriesAreValidMyBatisStatements() {
        Configuration configuration = new Configuration();
        configuration.addMapper(CommunityReportMapper.class);
        configuration.addMapper(CommunityContentModerationMapper.class);
        configuration.addMapper(CommunityQuestionAdminMapper.class);
        configuration.addMapper(CommunityMuteMapper.class);
        configuration.addMapper(CommunityAuditMapper.class);
        assertTrue(configuration.hasStatement(CommunityQuestionAdminMapper.class.getName() + ".list"));
        assertTrue(configuration.hasStatement(CommunityQuestionAdminMapper.class.getName() + ".answer"));
        var parameters = new HashMap<String, Object>();
        parameters.put("targetType", null);
        parameters.put("targetId", 57L);
        parameters.put("offset", 0L);
        parameters.put("pageSize", 10);
        String sql = configuration.getMappedStatement(CommunityAuditMapper.class.getName() + ".list")
                .getBoundSql(parameters).getSql().toLowerCase().replaceAll("\\s+", " ");
        assertTrue(sql.contains("where l.target_id=?"), sql);
    }
}
