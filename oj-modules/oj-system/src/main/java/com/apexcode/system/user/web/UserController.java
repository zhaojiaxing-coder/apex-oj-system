package com.apexcode.system.user.web;

import com.apexcode.common.core.controller.BaseController;
import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.domain.TableDataInfo;
import com.apexcode.system.user.model.UserRequests.ChangeUserStatusRequest;
import com.apexcode.system.user.model.UserRequests.UserListQuery;
import com.apexcode.system.user.service.UserAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController extends BaseController {

    private final UserAdminService userService;

    @GetMapping("/list")
    public TableDataInfo list(UserListQuery userQueryDTO) {
        return getTableDataInfo(userService.list(userQueryDTO));
    }

    @PutMapping("/updateStatus")
    public R<Void> updateStatus(@RequestBody ChangeUserStatusRequest userDTO) {
        return toR(userService.updateStatus(userDTO));
    }
}
