package com.apexcode.system.domain;


import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@TableName("tb_sys_user")
@Data
public class sysUser  {
    @TableId(type = IdType.ASSIGN_ID)
    private Long userId; // 不再使用 auto-increment

    private String userAccount;

    private String password;

    private Long createBy;

    private LocalDateTime createTime;

    private Long updateBy;

    private LocalDateTime updateTime;
}
