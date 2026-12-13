package com.apexcode.system.community;

import com.apexcode.common.core.community.CommunityVocabulary.*;
import com.apexcode.common.core.enums.UserIdentity;
import com.apexcode.common.mybatis.message.InboxNotificationService;
import com.apexcode.common.mybatis.message.mapper.InboxNotificationMapper;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.common.security.service.TokenService;
import com.apexcode.system.community.mapper.*;
import com.apexcode.system.community.model.CommunityModerationModels.*;
import com.apexcode.system.community.service.*;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.*;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CommunityAdminMysqlIT {
    @Test
    void oneAnswerAndOneDecisionPerTarget() throws Exception {
        String db = System.getenv("COMMUNITY_TEST_DB");
        assertTrue(db != null && db.matches("apex_community_test_[0-9]+"));
        int port = Integer.parseInt(System.getenv("COMMUNITY_TEST_PORT"));
        var ds = new UnpooledDataSource("com.mysql.cj.jdbc.Driver", "jdbc:mysql://127.0.0.1:" + port + "/" + db,
                System.getenv("COMMUNITY_TEST_USER"), System.getenv("COMMUNITY_TEST_PASSWORD"));
        var config = new Configuration(new Environment("test", new JdbcTransactionFactory(), ds));
        config.addMappers("com.apexcode.system.community.mapper");
        config.addMapper(InboxNotificationMapper.class);
        try (var session = new SqlSessionFactoryBuilder().build(config).openSession(false);
             var sql = session.getConnection().createStatement()) {
            try {
                sql.executeUpdate("""
                        INSERT INTO tb_community_contest_question(question_id,exam_id,asker_id,question_content,question_status)
                        VALUES(11,77,21,'私有问题','OPEN')
                        """);
                sql.executeUpdate("""
                        INSERT INTO tb_community_post(post_id,author_id,post_type,category,title,content,post_status)
                        VALUES(31,21,'DISCUSSION','GENERAL','标题','正文','VISIBLE')
                        """);
                sql.executeUpdate("""
                        INSERT INTO tb_community_report(report_id,reporter_id,target_type,target_id,reason_type,report_status)
                        VALUES(41,22,'POST',31,'SPAM','PENDING')
                        """);
                var tokens = mock(TokenService.class);
                when(tokens.requireUser(UserIdentity.ADMIN)).thenReturn(21L);
                var inbox = new InboxNotificationService(session.getMapper(InboxNotificationMapper.class));
                var audit = session.getMapper(CommunityAuditMapper.class);
                var qa = new CommunityQuestionAdminService(session.getMapper(CommunityQuestionAdminMapper.class),
                        audit, tokens, inbox);
                var page = new PageQuery();
                page.setExamId(77L);
                assertEquals(1, qa.list(page).getRows().size());
                var answer = new AnswerRequest();
                answer.setReason("更正题面");
                answer.setPrivateAnswer("私答");
                answer.setPublicClarification("公开文字");
                qa.answer(11, answer);
                assertThrows(ServiceException.class, () -> qa.answer(11, answer));
                assertEquals(0, qa.list(page).getTotal());
                var mapper = session.getMapper(CommunityContentModerationMapper.class);
                var moderation = new CommunityContentModerationService(mapper, audit, tokens, inbox);
                var reports = new CommunityReportService(session.getMapper(CommunityReportMapper.class),
                        audit, moderation, tokens, inbox);
                assertEquals(1, reports.listPending(1, 10).getRows().size());
                var resolve = new ResolveReportRequest();
                resolve.setReason("广告");
                resolve.setDecision(ReportDecision.RESOLVE);
                resolve.setAction(ModerationAction.HIDE);
                reports.resolve(41, resolve);
                assertThrows(ServiceException.class, () -> reports.resolve(41, resolve));
                assertEquals("HIDDEN", mapper.lockPost(31).getStatus());
                assertEquals(0, reports.listPending(1, 10).getTotal());
                assertEquals(3, audit.count(null, null));
                assertEquals("RESOLVE_REPORT", audit.list("REPORT", 41L, 0, 10).getFirst().getActionType());
                try (var result = sql.executeQuery("SELECT message_content FROM tb_message_text")) {
                    int count = 0;
                    while (result.next()) {
                        assertFalse(result.getString(1).contains("私答"));
                        count++;
                    }
                    assertEquals(3, count);
                }
            } finally {
                session.rollback(true);
            }
        }
    }
}
