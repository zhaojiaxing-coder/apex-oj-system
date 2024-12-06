package com.apexcode.system.domain;


import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import lombok.Data;

import java.time.LocalDateTime;

@TableName("tb_sys_user")
@Data

public class sysUser  {
    private Long userId;
    private String userAccount;
    private String password;
    private Long createBy;
    private LocalDateTime createTime;
    private Long updateBy;
    private LocalDateTime updateTime;
}
