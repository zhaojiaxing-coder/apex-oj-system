package com.apexcode.friend.learning.web;

import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.friend.learning.model.CollectionView;
import com.apexcode.friend.learning.model.UpdateProgressRequest;
import com.apexcode.friend.learning.service.LearningCollectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/learning/collections")
@RequiredArgsConstructor
public class LearningCollectionController {
    private final LearningCollectionService service;

    @GetMapping
    public TableDataInfo list(@RequestParam(defaultValue = "false") boolean mine,
                              @RequestParam(defaultValue = "1") int pageNum,
                              @RequestParam(defaultValue = "20") int pageSize) {
        return service.list(mine, pageNum, pageSize);
    }

    @GetMapping("/{id}")
    public R<CollectionView> detail(@PathVariable long id) {
        return R.ok(service.detail(id));
    }

    @PostMapping("/join/{id}")
    public R<Void> join(@PathVariable long id) {
        service.join(id);
        return R.ok();
    }

    @DeleteMapping("/join/{id}")
    public R<Void> leave(@PathVariable long id) {
        service.leave(id);
        return R.ok();
    }

    @GetMapping("/{id}/progress")
    public R<CollectionView> progress(@PathVariable long id) {
        return R.ok(service.progress(id));
    }

    @PutMapping("/progress")
    public R<Void> update(@RequestBody UpdateProgressRequest change) {
        service.setProgress(change);
        return R.ok();
    }
}
