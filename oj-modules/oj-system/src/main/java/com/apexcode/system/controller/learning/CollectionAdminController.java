package com.apexcode.system.controller.learning;

import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.system.domain.learning.CollectionAdminView;
import com.apexcode.system.domain.learning.LearningCollectionDTO;
import com.apexcode.system.service.learning.CollectionAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/learning/collections")
@RequiredArgsConstructor
public class CollectionAdminController {
    private final CollectionAdminService service;

    @GetMapping
    public TableDataInfo list(@RequestParam(defaultValue = "1") int pageNum,
                              @RequestParam(defaultValue = "20") int pageSize) {
        return service.list(pageNum, pageSize);
    }

    @GetMapping("/{id}")
    public R<CollectionAdminView> detail(@PathVariable long id) {
        return R.ok(service.detail(id));
    }

    @PostMapping
    public R<String> create(@RequestBody LearningCollectionDTO draft) {
        return R.ok(service.create(draft).toString());
    }

    @PutMapping("/{id}")
    public R<Void> edit(@PathVariable long id, @RequestBody LearningCollectionDTO draft) {
        draft.setCollectionId(id);
        service.edit(draft);
        return R.ok();
    }

    @PutMapping("/{id}/publish/{status}")
    public R<Void> publish(@PathVariable long id, @PathVariable int status) {
        service.publish(id, status);
        return R.ok();
    }
}
