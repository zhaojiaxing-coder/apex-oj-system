package com.apexcode.friend.user.web;

import com.apexcode.common.core.constants.HttpConstants;
import com.apexcode.common.core.controller.BaseController;
import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.domain.vo.LoginUserVO;
import com.apexcode.friend.user.model.UserRequests.PhoneCodeRequest;
import com.apexcode.friend.user.model.UserRequests.UpdateProfileRequest;
import com.apexcode.friend.user.model.UserVO;
import com.apexcode.friend.user.service.UserAccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController extends BaseController {

    private final UserAccountService userService;

    @PostMapping("/sendCode")
    public R<Void> sendCode(@RequestBody PhoneCodeRequest userDTO) {
        return toR(userService.sendCode(userDTO));
    }

    @PostMapping("/code/login")
    public R<String> codeLogin(@RequestBody PhoneCodeRequest userDTO) {
        return R.ok(userService.codeLogin(userDTO.getPhone(),userDTO.getCode()));
    }

    @DeleteMapping("/logout")
    public R<Void> logout(@RequestHeader(HttpConstants.AUTHENTICATION) String token) {
        return toR(userService.logout(token));
    }

    @GetMapping("/info")
    public R<LoginUserVO> info(@RequestHeader(HttpConstants.AUTHENTICATION) String token) {
        return userService.info(token);
    }

    @GetMapping("/detail")
    public R<UserVO> detail() {
        return R.ok(userService.detail());
    }

    @PutMapping("/head-image/update")
    public R<Void> updateHeadImage(@RequestBody UpdateProfileRequest userUpdateDTO) {
        return toR(userService.updateHeadImage(userUpdateDTO.getHeadImage()));
    }
}
