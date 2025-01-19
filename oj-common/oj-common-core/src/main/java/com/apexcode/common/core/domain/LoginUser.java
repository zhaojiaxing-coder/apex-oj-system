package com.apexcode.common.core.domain;

import lombok.Data;

@Data
public class LoginUser {
    private String nickName;
    private Integer identity; // 1 为普通用户   2 为管理员
}
