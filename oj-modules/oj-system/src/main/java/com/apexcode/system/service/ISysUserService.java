package com.apexcode.system.service;

import com.apexcode.common.core.domain.R;
import com.apexcode.system.domain.sysuser.dto.LoginDTO;
import com.apexcode.system.domain.sysuser.dto.SysUserSaveDTO;

public interface ISysUserService {

    R<String> login(String userAccount, String password);

    boolean logout(String token);

//    R<LoginUserVO> info(String token);

    int add(SysUserSaveDTO sysUserSaveDTO);

}
