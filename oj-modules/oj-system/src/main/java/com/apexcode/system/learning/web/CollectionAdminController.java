package com.apexcode.system.learning.web;

import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.system.learning.model.CollectionAdminView;
import com.apexcode.system.learning.model.SaveCollectionRequest;
import com.apexcode.system.learning.service.CollectionAdminService;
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
    public R<String> create(@RequestBody SaveCollectionRequest draft) {
        return R.ok(service.create(draft).toString());
    }

    @PutMapping("/{id}")
    public R<Void> edit(@PathVariable long id, @RequestBody SaveCollectionRequest draft) {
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
