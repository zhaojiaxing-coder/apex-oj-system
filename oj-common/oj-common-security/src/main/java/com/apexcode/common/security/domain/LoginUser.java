package com.apexcode.common.security.domain;

import lombok.Data;

@Data
public class LoginUser {
    private Integer identity; // 1 为普通用户   2 为管理员
}
