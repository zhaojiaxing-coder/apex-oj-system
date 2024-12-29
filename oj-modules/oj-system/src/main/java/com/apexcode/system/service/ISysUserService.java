package com.apexcode.system.service;

import com.apexcode.common.core.domain.Result;
import com.apexcode.system.domain.sysuser.dto.LoginDTO;

public interface ISysUserService {
    Result<Void> login(LoginDTO loginDTO);

}
