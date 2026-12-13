package com.apexcode.friend.community;

import com.apexcode.common.core.community.CommunityVocabulary.*;
import com.apexcode.common.core.enums.UserIdentity;
import com.apexcode.common.mybatis.message.InboxNotificationService;
import com.apexcode.common.mybatis.message.mapper.InboxNotificationMapper;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.common.security.service.TokenService;
import com.apexcode.friend.community.access.CommunityAccess;
import com.apexcode.friend.community.access.mapper.CommunityAccessMapper;
import com.apexcode.friend.community.comment.mapper.CommunityCommentMapper;
import com.apexcode.friend.community.comment.model.CommunityCommentModels.*;
import com.apexcode.friend.community.comment.service.CommunityCommentService;
import com.apexcode.friend.community.interaction.mapper.CommunityInteractionMapper;
import com.apexcode.friend.community.interaction.model.CommunityInteractionModels.*;
import com.apexcode.friend.community.interaction.service.CommunityInteractionService;
import com.apexcode.friend.community.post.mapper.CommunityPostMapper;
import com.apexcode.friend.community.post.model.CommunityPostModels.*;
import com.apexcode.friend.community.post.service.CommunityPostService;
import com.apexcode.friend.community.question.mapper.CommunityQuestionMapper;
import com.apexcode.friend.community.question.model.CommunityQuestionModels.*;
import com.apexcode.friend.community.question.service.CommunityQuestionService;
import com.apexcode.friend.message.mapper.UserMessageMapper;
import com.apexcode.friend.message.model.InboxRequests.UserMessageQueryDTO;
import org.apache.ibatis.datasource.unpooled.UnpooledDataSource;
import org.apache.ibatis.mapping.Environment;
import org.apache.ibatis.session.*;
import org.apache.ibatis.transaction.jdbc.JdbcTransactionFactory;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** 仅显式选取 IT 时运行。使用本机专用空测试库，在一个 JDBC 事务中验证后回滚。 */
class CommunityMysqlIT {
    @Test
    void contestLifecycleAndInbox() throws Exception {
        String db = System.getenv("COMMUNITY_TEST_DB");
        assertTrue(db != null && db.matches("apex_community_test_[0-9]+"));
        int port = Integer.parseInt(System.getenv("COMMUNITY_TEST_PORT"));
        var ds = new UnpooledDataSource("com.mysql.cj.jdbc.Driver", "jdbc:mysql://127.0.0.1:" + port + "/" + db,
                System.getenv("COMMUNITY_TEST_USER"), System.getenv("COMMUNITY_TEST_PASSWORD"));
        var config = new Configuration(new Environment("test", new JdbcTransactionFactory(), ds));
        config.addMapper(CommunityAccessMapper.class);
        config.addMapper(CommunityPostMapper.class);
        config.addMapper(CommunityCommentMapper.class);
        config.addMapper(CommunityInteractionMapper.class);
        config.addMapper(CommunityQuestionMapper.class);
        config.addMapper(InboxNotificationMapper.class);
        config.addMapper(UserMessageMapper.class);
        try (var session = new SqlSessionFactoryBuilder().build(config).openSession(false);
             var sql = session.getConnection().createStatement()) {
            try {
                sql.executeUpdate("""
                        INSERT INTO tb_user(user_id,nick_name,phone,status,create_by,create_time)
                        VALUES(101,'甲','test101',1,1,NOW()),(102,'乙','test102',1,1,NOW())
                        """);
                sql.executeUpdate("""
                        INSERT INTO tb_exam(exam_id,title,status,start_time,end_time,create_by,create_time)
                        VALUES(201,'模拟赛',1,NOW()-INTERVAL 1 HOUR,NOW()+INTERVAL 1 HOUR,1,NOW())
                        """);
                sql.executeUpdate("INSERT INTO tb_user_exam(user_exam_id,user_id,exam_id,create_by,create_time)"
                        + " VALUES(301,101,201,101,NOW())");
                var tokens = mock(TokenService.class);
                when(tokens.requireUser(UserIdentity.ORDINARY)).thenReturn(101L);
                var posts = session.getMapper(CommunityPostMapper.class);
                var access = new CommunityAccess(tokens, session.getMapper(CommunityAccessMapper.class), posts);
                var forum = new CommunityPostService(posts, access);
                var qa = new CommunityQuestionService(session.getMapper(CommunityQuestionMapper.class), access);
                var ask = new AskRequest();
                ask.setContent("私有问题");
                qa.ask(201, ask);
                sql.executeUpdate("UPDATE tb_community_contest_question SET private_answer='私答',"
                        + "public_clarification='全场澄清',question_status='ANSWERED',answer_time=NOW(3) WHERE asker_id=101");
                assertEquals("私答", ((OwnQuestionView) qa.ownQuestions(201, 1, 10).getRows().getFirst()).getPrivateAnswer());
                var draft = new WriteRequest();
                draft.setType("CONTEST_REVIEW");
                draft.setCategory("STRATEGY");
                draft.setExamId(201L);
                draft.setTitle("赛后总结");
                draft.setContent("图论与搜索");
                draft.setTags(List.of("Graph", "GRAPH", "搜索"));
                assertThrows(ServiceException.class, () -> forum.create(draft));
                when(tokens.requireUser(UserIdentity.ORDINARY)).thenReturn(102L);
                assertThrows(ServiceException.class, () -> qa.ask(201, ask));
                assertThrows(ServiceException.class, () -> qa.clarifications(201, 1, 10));
                sql.executeUpdate("UPDATE tb_exam SET end_time=NOW() WHERE exam_id=201");
                session.clearCache();
                assertEquals(0, qa.ownQuestions(201, 1, 10).getTotal());
                var published = (ClarificationView) qa.clarifications(201, 1, 10).getRows().getFirst();
                assertEquals("全场澄清", published.getContent());
                long post = forum.create(draft);
                assertEquals(2, forum.detail(post).getTags().size());
                when(tokens.requireUser(UserIdentity.ORDINARY)).thenReturn(101L);
                checkInteraction(session, access, forum, post, tokens);
            } finally {
                session.rollback(true);
            }
        }
    }

    // 订阅按最新可见回复排序。隐藏该回复后不能再泄露其活动时间。
    private void checkSubscriptionOrder(SqlSession session, CommunityPostService forum,
                                        CommunityInteractionService reactions, long post, long reply) throws Exception {
        var query = new Query();
        query.setScope("SUBSCRIBED");
        try (var sql = session.getConnection().createStatement()) {
            sql.executeUpdate("UPDATE tb_community_post SET create_time=NOW()-INTERVAL 2 DAY WHERE post_id=" + post);
            sql.executeUpdate("""
                    INSERT INTO tb_community_post(post_id,author_id,post_type,category,title,content,post_status,create_time)
                    VALUES(99,102,'DISCUSSION','GENERAL','新帖子','正文','VISIBLE',NOW()-INTERVAL 1 DAY)
                    """);
            reactions.subscribe(99, true);
            assertEquals(post, ((Summary) forum.list(query).getRows().getFirst()).getPostId());
            sql.executeUpdate("UPDATE tb_community_comment SET comment_status='HIDDEN' WHERE comment_id=" + reply);
            session.clearCache();
            assertEquals(99L, ((Summary) forum.list(query).getRows().getFirst()).getPostId());
        }
    }

    private void checkInteraction(SqlSession session, CommunityAccess access, CommunityPostService forum,
                                  long post, TokenService tokens) throws Exception {
        var inbox = new InboxNotificationService(session.getMapper(InboxNotificationMapper.class));
        var messages = session.getMapper(UserMessageMapper.class);
        var mapper = session.getMapper(CommunityCommentMapper.class);
        var comments = new CommunityCommentService(mapper, session.getMapper(CommunityPostMapper.class), access, inbox);
        var reactions = new CommunityInteractionService(session.getMapper(CommunityInteractionMapper.class),
                mapper, access, inbox);
        reactions.like(post, true);
        reactions.like(post, true);
        reactions.favorite(post, true);
        reactions.subscribe(post, true);
        assertEquals(1, messages.countUnread(102L));
        var query = new Query();
        query.setTag("graph");
        query.setScope("favorites");
        query.setKeyword("%");
        assertEquals(0, forum.list(query).getTotal());
        query.setKeyword("图论");
        assertEquals(1, forum.list(query).getRows().size());
        var request = new CreateRequest();
        request.setContent("父评论");
        long parent = comments.create(post, request);
        request.setParentCommentId(parent);
        request.setContent("回复");
        long reply = comments.create(post, request);
        when(tokens.requireUser(UserIdentity.ORDINARY)).thenReturn(102L);
        var report = new ReportRequest();
        report.setTargetType(TargetType.COMMENT);
        report.setTargetId(reply);
        report.setReason(ReportReason.SPAM);
        long reportId = reactions.report(report);
        assertThrows(ServiceException.class, () -> reactions.report(report));
        var receipt = (ReportReceipt) reactions.myReports(1, 10).getRows().getFirst();
        assertEquals(reportId, receipt.getReportId());
        assertEquals("PENDING", receipt.getStatus());
        when(tokens.requireUser(UserIdentity.ORDINARY)).thenReturn(101L);
        assertEquals(0, reactions.myReports(1, 10).getTotal());
        comments.delete(post, parent);
        var page = comments.list(post, null, 1, 10);
        assertEquals(1, page.getTotal());
        var row = (CommentView) page.getRows().getFirst();
        assertNull(row.getContent());
        assertNull(row.getAuthorId());
        assertEquals(1, row.getReplyCount());
        assertEquals(1, comments.list(post, parent, 1, 10).getTotal());
        assertThrows(ServiceException.class, () -> comments.create(post, request));
        var received = messages.selectInbox(102L, new UserMessageQueryDTO());
        assertEquals(3, received.size());
        assertTrue(messages.selectInbox(101L, new UserMessageQueryDTO()).isEmpty());
        checkSubscriptionOrder(session, forum, reactions, post, reply);
        assertFalse(received.getFirst().isRead());
        assertTrue(messages.selectDetail(102L, received.getFirst().getMessageId()).getMessageContent().contains("" + post));
        try (var sql = session.getConnection().createStatement()) {
            sql.executeUpdate("UPDATE tb_exam SET end_time=NOW()+INTERVAL 1 HOUR WHERE exam_id=201");
        }
        session.clearCache();
        assertEquals(0, forum.list(query).getTotal());
        assertThrows(ServiceException.class, () -> forum.detail(post));
        assertThrows(ServiceException.class, () -> reactions.like(post, true));
        assertThrows(ServiceException.class, () -> comments.list(post, null, 1, 10));
    }
}
