package com.apexcode.friend.community.post.web;

import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.friend.community.post.model.CommunityPostModels.CategoryOption;
import com.apexcode.friend.community.post.model.CommunityPostModels.Detail;
import com.apexcode.friend.community.post.model.CommunityPostModels.EditRequest;
import com.apexcode.friend.community.post.model.CommunityPostModels.Query;
import com.apexcode.friend.community.post.model.CommunityPostModels.WriteRequest;
import com.apexcode.friend.community.post.service.CommunityPostService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/community")
@RequiredArgsConstructor
public class CommunityPostController {
    private final CommunityPostService service;

    @GetMapping("/categories")
    public R<List<CategoryOption>> categories() {
        return R.ok(service.categories());
    }

    @GetMapping("/posts")
    public TableDataInfo list(Query query) {
        return service.list(query);
    }

    @PostMapping("/posts")
    public R<String> create(@RequestBody WriteRequest request) {
        return R.ok(Long.toString(service.create(request)));
    }

    @GetMapping("/posts/{postId}")
    public R<Detail> detail(@PathVariable long postId) {
        return R.ok(service.detail(postId));
    }

    @PutMapping("/posts/{postId}")
    public R<Void> edit(@PathVariable long postId, @RequestBody EditRequest request) {
        service.edit(postId, request);
        return R.ok();
    }

    @DeleteMapping("/posts/{postId}")
    public R<Void> delete(@PathVariable long postId) {
        service.delete(postId);
        return R.ok();
    }
}
