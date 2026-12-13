package com.apexcode.friend.controller.learning;

import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.friend.domain.learning.CollectionView;
import com.apexcode.friend.domain.learning.LearningProgressDTO;
import com.apexcode.friend.service.learning.impl.LearningCollectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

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
    public R<Void> update(@RequestBody LearningProgressDTO change) {
        service.setProgress(change);
        return R.ok();
    }
}
