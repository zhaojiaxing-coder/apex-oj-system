package com.apexcode.system.auth.model;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;

public final class AdminRequests {
    private AdminRequests() {}

    @Data
    @Schema(name = "LoginDTO")
    public static class AdminLoginRequest {

        private String userAccount;

        private String password;
    }

    @Getter
    @Setter
    @Schema(name = "SysUserSaveDTO")
    public static class CreateAdminRequest {

        @Schema(description = "用户账号")
        private String userAccount;

        @Schema(description = "用户密码")
        private String password;
    }
}
