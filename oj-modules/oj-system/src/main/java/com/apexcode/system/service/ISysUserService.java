package com.apexcode.system.service;

import com.apexcode.common.core.domain.R;
import com.apexcode.system.domain.sysuser.dto.LoginDTO;

public interface ISysUserService {

    R<String> login(String userAccount, String password);

}
