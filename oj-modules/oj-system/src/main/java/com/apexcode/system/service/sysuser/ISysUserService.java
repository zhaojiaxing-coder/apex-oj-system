package com.apexcode.system.service.sysuser;

import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.domain.vo.LoginUserVO;
import com.apexcode.system.domain.sysuser.dto.SysUserSaveDTO;

public interface ISysUserService {

    R<String> login(String userAccount, String password);

    boolean logout(String token);

    R<LoginUserVO> info(String token);

    int add(SysUserSaveDTO sysUserSaveDTO);

}
