package com.apexcode.friend.community.comment.web;

import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.friend.community.comment.model.CommunityCommentModels.CreateRequest;
import com.apexcode.friend.community.comment.service.CommunityCommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/community/posts/{postId}/comments")
@RequiredArgsConstructor
public class CommunityCommentController {
    private final CommunityCommentService service;

    @GetMapping
    public TableDataInfo list(@PathVariable long postId,
                              @RequestParam(required = false) Long parentId,
                              @RequestParam(defaultValue = "1") int pageNum,
                              @RequestParam(defaultValue = "20") int pageSize) {
        return service.list(postId, parentId, pageNum, pageSize);
    }

    @PostMapping
    public R<String> create(@PathVariable long postId, @RequestBody CreateRequest request) {
        return R.ok(Long.toString(service.create(postId, request)));
    }

    @DeleteMapping("/{commentId}")
    public R<Void> delete(@PathVariable long postId, @PathVariable long commentId) {
        service.delete(postId, commentId);
        return R.ok();
    }
}
