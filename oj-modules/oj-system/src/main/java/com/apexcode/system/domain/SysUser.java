package com.apexcode.system.domain;


import com.apexcode.common.core.domain.BaseEntity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDateTime;

@Getter
@Setter
@ToString
@TableName("tb_sys_user")
public class SysUser extends BaseEntity {
    @TableId(type = IdType.ASSIGN_ID)
    private Long userId; // 不再使用 auto-increment

    private String userAccount;

    private String password;


    public static void main(String[] args) {
        SysUser sysUser = new SysUser();
        sysUser.setUserAccount("123");
        System.out.println(sysUser.getUserAccount());
        System.out.println(sysUser);
    }

}
