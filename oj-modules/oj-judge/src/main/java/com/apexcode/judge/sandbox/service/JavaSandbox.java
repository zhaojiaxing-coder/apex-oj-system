package com.apexcode.judge.sandbox.service;

import com.apexcode.judge.sandbox.model.SandboxExecutionResult;

import java.util.List;

public interface JavaSandbox {
    SandboxExecutionResult execute(Long userId, String userCode, List<String> inputList);
}
