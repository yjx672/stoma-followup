package com.hospital.stoma.common;

import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 全局异常处理骨架：业务异常与错误码在后续阶段进一步细化。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(Exception.class)
    public ApiResponse<Void> handleException(Exception ex) {
        return ApiResponse.failure(500, ex.getMessage() == null ? "服务器内部错误" : ex.getMessage());
    }
}