package com.apexcode.judge.service.impl;

import com.apexcode.judge.domain.SandBoxExecuteResult;
import com.apexcode.judge.service.ISandboxService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * @ClassName SandboxServiceImpl
 * @Description
 * @Author ZJX
 * @Date 2025/3/31 16:33
 * @Version 1.0
 **/

@Service
@Slf4j
public class SandboxServiceImpl implements ISandboxService {
    @Override
    public SandBoxExecuteResult exeJavaCode(Long userId, String userCode, List<String> inputList) {
        return null;
    }
}
