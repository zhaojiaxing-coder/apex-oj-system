package com.apexcode.common.security.handler;

import com.apexcode.common.core.domain.R;
import com.apexcode.common.core.enums.ResultCode;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * 请求方式不支持异常处理
     *
     * @param e       异常对象
     * @param request 请求对象
     * @return 通用返回结果
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public R<?> handleHttpRequestMethodNotSupported(HttpRequestMethodNotSupportedException e, HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        // 记录日志
         log.error("请求地址 '{}' 不支持 '{}' 请求", requestURI, e.getMethod());
        return R.fail(ResultCode.ERROR);
    }

    /**
     * 拦截运行时异常
     *
     * @param e       异常对象
     * @param request 请求对象
     * @return 通用返回结果
     */
    @ExceptionHandler(RuntimeException.class)
    public R<?> handleRuntimeException(RuntimeException e, HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        // 记录日志
         log.error("请求地址 '{}' 发生运行时异常.", requestURI, e);
        return R.fail(ResultCode.ERROR);
    }

    /**
     * 系统异常处理
     *
     * @param e       异常对象
     * @param request 请求对象
     * @return 通用返回结果
     */
    @ExceptionHandler(Exception.class)
    public R<?> handleException(Exception e, HttpServletRequest request) {
        String requestURI = request.getRequestURI();
        // 记录日志
         log.error("请求地址 '{}' 发生异常.", requestURI, e);
        return R.fail(ResultCode.ERROR);
    }
}
