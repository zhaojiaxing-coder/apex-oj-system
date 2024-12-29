package com.apexcode.system.domain;


import com.apexcode.common.core.domain.BaseEntity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("tb_sys_user")
public class sysUser extends BaseEntity {
    @TableId(type = IdType.ASSIGN_ID)
    private Long userId; // 不再使用 auto-increment

    private String userAccount;

    private String password;

    private Long createBy;

    private LocalDateTime createTime;

    private Long updateBy;

    private LocalDateTime updateTime;
}
