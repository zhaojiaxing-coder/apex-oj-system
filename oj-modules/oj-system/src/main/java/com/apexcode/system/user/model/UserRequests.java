package com.apexcode.system.user.model;

import com.apexcode.common.core.domain.PageQueryDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

public final class UserRequests {
    private UserRequests() {}

    @Getter
    @Setter
    @Schema(name = "UserDTO")
    public static class ChangeUserStatusRequest {

        private Long userId;

        private Integer status;
    }

    @Getter
    @Setter
    @Schema(name = "UserQueryDTO")
    public static class UserListQuery extends PageQueryDTO {

        private Long userId;

        private String nickName;
    }
}
