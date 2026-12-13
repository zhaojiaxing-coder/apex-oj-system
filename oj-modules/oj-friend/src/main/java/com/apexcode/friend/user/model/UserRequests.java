package com.apexcode.friend.user.model;

import lombok.Getter;
import lombok.Setter;

public final class UserRequests {
    private UserRequests() {}

    @Getter
    @Setter
    public static class PhoneCodeRequest {

        private String phone;

        private String code;
    }

    @Getter
    @Setter
    public static class UpdateProfileRequest {

        private String headImage;

        private String nickName;

        private Integer sex;

        private String schoolName;

        private String majorName;

        private String phone;

        private String email;

        private String wechat;

        private String introduce;
    }
}
