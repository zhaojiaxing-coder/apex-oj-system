package com.apexcode.friend.community.post.service;

import com.apexcode.common.core.community.CommunityVocabulary.Category;
import com.apexcode.common.core.community.CommunityVocabulary.PostListScope;
import com.apexcode.common.core.community.CommunityVocabulary.PostType;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.common.core.enums.PublicationStatus;
import com.apexcode.common.core.enums.ResultCode;
import com.apexcode.common.security.community.CommunityInput.Tag;
import com.apexcode.common.security.community.CommunityInput;
import com.apexcode.common.security.exception.ServiceException;
import com.apexcode.friend.community.access.CommunityAccess;
import com.apexcode.friend.community.post.mapper.CommunityPostMapper.PostTagRow;
import com.apexcode.friend.community.post.mapper.CommunityPostMapper;
import com.apexcode.friend.community.post.model.CommunityPostModels.CategoryOption;
import com.apexcode.friend.community.post.model.CommunityPostModels.Detail;
import com.apexcode.friend.community.post.model.CommunityPostModels.EditRequest;
import com.apexcode.friend.community.post.model.CommunityPostModels.Filter;
import com.apexcode.friend.community.post.model.CommunityPostModels.Query;
import com.apexcode.friend.community.post.model.CommunityPostModels.Summary;
import com.apexcode.friend.community.post.model.CommunityPostModels.WriteRequest;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CommunityPostService {
    private static final int MAX_KEYWORD_LENGTH = 100;

    private final CommunityPostMapper mapper;
    private final CommunityAccess access;

    public List<CategoryOption> categories() {
        access.reader();
        return java.util.Arrays.stream(Category.values())
                .map(category -> new CategoryOption(category.name(), category.getLabel())).toList();
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public TableDataInfo list(Query query) {
        long userId = access.reader();
        Query filter = query == null ? new Query() : query;
        PostListScope scope = CommunityInput.enumValue(filter.getScope(), PostListScope::valueOf);
        Category category = filter.getCategory() == null || filter.getCategory().isBlank() ? null
                : CommunityInput.enumValue(filter.getCategory(), Category::valueOf);
        String keyword = CommunityInput.optionalText(filter.getKeyword(), MAX_KEYWORD_LENGTH);
        if (filter.getExamId() != null) CommunityInput.requirePositiveId(filter.getExamId());
        var criteria = new Filter(scope, category, filter.getExamId(), keyword, normalizeSearchTag(filter.getTag()));
        int size = CommunityInput.pageSize(filter.getPageSize());
        long offset = CommunityInput.pageOffset(filter.getPageNum(), size);
        long total = mapper.countPosts(userId, criteria, PublicationStatus.PUBLISHED.code());
        List<Summary> posts = mapper.listPosts(userId, criteria, offset, size, PublicationStatus.PUBLISHED.code());
        attachTags(posts);
        return TableDataInfo.success(posts, total);
    }

    @Transactional(readOnly = true)
    public Detail detail(long postId) {
        CommunityInput.requirePositiveId(postId);
        long userId = access.reader();
        Detail post = mapper.selectVisiblePost(postId, userId, PublicationStatus.PUBLISHED.code());
        if (post == null) throw missing();
        attachTags(List.of(post));
        return post;
    }

    @Transactional
    public long create(WriteRequest request) {
        long userId = access.writer();
        if (request == null) throw CommunityInput.invalid();
        PostType type = CommunityInput.enumValue(request.getType(), PostType::valueOf);
        Category category = CommunityInput.enumValue(request.getCategory(), Category::valueOf);
        Long examId = request.getExamId();
        if (type == PostType.DISCUSSION && examId != null) throw CommunityInput.invalid();
        if (type == PostType.CONTEST_REVIEW) access.requireFinishedExam(examId);
        List<Tag> tags = CommunityInput.tags(request.getTags());
        String title = CommunityInput.requiredText(request.getTitle(), CommunityInput.MAX_POST_TITLE);
        String content = CommunityInput.requiredText(request.getContent(), CommunityInput.MAX_POST_CONTENT);
        long postId = IdWorker.getId();
        requireOne(mapper.insertPost(postId, userId, type, category, examId, title, content));
        insertTags(postId, tags);
        return postId;
    }

    @Transactional
    public void edit(long postId, EditRequest request) {
        CommunityInput.requirePositiveId(postId);
        long userId = access.writer();
        if (request == null) throw CommunityInput.invalid();
        Detail current = access.openForDiscussion(postId);
        if (current.getAuthorId() != userId) throw missing();
        Category category = CommunityInput.enumValue(request.getCategory(), Category::valueOf);
        String title = CommunityInput.requiredText(request.getTitle(), CommunityInput.MAX_POST_TITLE);
        String content = CommunityInput.requiredText(request.getContent(), CommunityInput.MAX_POST_CONTENT);
        List<Tag> tags = CommunityInput.tags(request.getTags());
        mapper.editOwnedPost(postId, userId, category, title, content);
        mapper.deleteTags(postId);
        insertTags(postId, tags);
    }

    @Transactional
    public void delete(long postId) {
        CommunityInput.requirePositiveId(postId);
        long userId = access.writer();
        access.visibleForUpdate(postId);
        requireOne(mapper.deleteOwnedPost(postId, userId));
    }

    private static String normalizeSearchTag(String value) {
        if (value == null || value.isBlank()) return null;
        return CommunityInput.requiredText(value, CommunityInput.MAX_TAG_LENGTH).toLowerCase(Locale.ROOT);
    }

    private void attachTags(List<? extends Summary> posts) {
        if (posts.isEmpty()) return;
        List<Long> ids = posts.stream().map(Summary::getPostId).toList();
        Map<Long, List<String>> tagsByPost = new LinkedHashMap<>();
        for (PostTagRow tag : mapper.selectTags(ids)) {
            tagsByPost.computeIfAbsent(tag.postId(), ignored -> new ArrayList<>()).add(tag.tagName());
        }
        posts.forEach(post -> post.setTags(tagsByPost.getOrDefault(post.getPostId(), List.of())));
    }

    private void insertTags(long postId, List<Tag> tags) {
        if (!tags.isEmpty() && mapper.insertTags(postId, tags) != tags.size()) {
            throw new IllegalStateException("帖子标签写入不完整");
        }
    }

    private static void requireOne(int affected) {
        if (affected != 1) throw missing();
    }

    private static ServiceException missing() {
        return new ServiceException(ResultCode.FAILED_NOT_EXISTS);
    }
}
