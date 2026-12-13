package com.apexcode.judge.sandbox.model;

import com.apexcode.common.core.enums.CodeRunStatus;
import lombok.Data;

import java.util.List;

@Data
public class SandboxExecutionResult {

    private CodeRunStatus runStatus;  //执行结果

    private String exeMessage;   //异常信息

    private List<String> outputList; //执行结果

    private Long useMemory;  // 占用内存，字节

    private Long useTime;   //消耗时间   ms

    public static SandboxExecutionResult fail(CodeRunStatus runStatus, String errorMsg) {
        SandboxExecutionResult result = new SandboxExecutionResult();
        result.setRunStatus(runStatus);
        result.setExeMessage(errorMsg);
        return result;
    }

    public static SandboxExecutionResult fail(CodeRunStatus runStatus) {
        SandboxExecutionResult result = new SandboxExecutionResult();
        result.setRunStatus(runStatus);
        result.setExeMessage(runStatus.getMsg());
        return result;
    }

    public static SandboxExecutionResult fail(CodeRunStatus runStatus, List<String> outputList,
                                            Long useMemory, Long useTime) {
        SandboxExecutionResult result = new SandboxExecutionResult();
        result.setRunStatus(runStatus);
        result.setExeMessage(runStatus.getMsg());
        result.setOutputList(outputList);
        result.setUseMemory(useMemory);
        result.setUseTime(useTime);
        return result;
    }

    public static SandboxExecutionResult success(CodeRunStatus runStatus, List<String> outputList,
                                            Long useMemory, Long useTime) {
        SandboxExecutionResult result = new SandboxExecutionResult();
        result.setRunStatus(runStatus);
        result.setOutputList(outputList);
        result.setUseMemory(useMemory);
        result.setUseTime(useTime);
        return result;
    }
}
