package com.apexcode.friend.community.interaction.web;

import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.friend.community.interaction.model.CommunityInteractionModels.ReportRequest;
import com.apexcode.friend.community.interaction.model.CommunityInteractionModels.ToggleRequest;
import com.apexcode.friend.community.interaction.service.CommunityInteractionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/community")
@RequiredArgsConstructor
public class CommunityInteractionController {
    private final CommunityInteractionService service;

    @PutMapping("/posts/{postId}/like")
    public R<Void> like(@PathVariable long postId, @RequestBody ToggleRequest request) {
        service.like(postId, request.getActive());
        return R.ok();
    }

    @PutMapping("/posts/{postId}/favorite")
    public R<Void> favorite(@PathVariable long postId, @RequestBody ToggleRequest request) {
        service.favorite(postId, request.getActive());
        return R.ok();
    }

    @PutMapping("/posts/{postId}/subscription")
    public R<Void> subscribe(@PathVariable long postId, @RequestBody ToggleRequest request) {
        service.subscribe(postId, request.getActive());
        return R.ok();
    }

    @GetMapping("/reports")
    public TableDataInfo myReports(@RequestParam(defaultValue = "1") int pageNum,
                                   @RequestParam(defaultValue = "20") int pageSize) {
        return service.myReports(pageNum, pageSize);
    }

    @PostMapping("/reports")
    public R<String> report(@RequestBody ReportRequest request) {
        return R.ok(Long.toString(service.report(request)));
    }
}
