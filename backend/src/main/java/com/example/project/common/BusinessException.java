package com.example.project.common;

import lombok.Getter;

/**
 * 业务异常：携带与 HTTP 一致的业务码与提示消息，由 GlobalExceptionHandler 统一映射。
 */
@Getter
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** 业务码，与 HTTP 状态码一致 */
    private final int code;

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public BusinessException(ResultCode resultCode) {
        super(resultCode.getMessage());
        this.code = resultCode.getCode();
    }

    public BusinessException(ResultCode resultCode, String message) {
        super(message);
        this.code = resultCode.getCode();
    }

    /** 便捷构造：400 */
    public static BusinessException badRequest(String message) {
        return new BusinessException(ResultCode.BAD_REQUEST, message);
    }

    /** 便捷构造：401 */
    public static BusinessException unauthorized(String message) {
        return new BusinessException(ResultCode.UNAUTHORIZED, message);
    }

    /** 便捷构造：403 */
    public static BusinessException forbidden(String message) {
        return new BusinessException(ResultCode.FORBIDDEN, message);
    }

    /** 便捷构造：404 */
    public static BusinessException notFound(String message) {
        return new BusinessException(ResultCode.NOT_FOUND, message);
    }

    /** 便捷构造：409 */
    public static BusinessException conflict(String message) {
        return new BusinessException(ResultCode.CONFLICT, message);
    }

    /** 便捷构造：503 */
    public static BusinessException serviceUnavailable(String message) {
        return new BusinessException(ResultCode.SERVICE_UNAVAILABLE, message);
    }
}
