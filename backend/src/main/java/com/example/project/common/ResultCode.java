package com.example.project.common;

import lombok.Getter;

/**
 * 全局错误码枚举，HTTP 状态与 code 严格一致（见接口说明第一章）。
 */
@Getter
public enum ResultCode {

    /** 成功 */
    SUCCESS(200, "success"),
    /** 参数校验失败 */
    BAD_REQUEST(400, "参数校验失败"),
    /** 未登录、令牌失效或版本不匹配 */
    UNAUTHORIZED(401, "未登录或登录已失效"),
    /** 无权限 */
    FORBIDDEN(403, "无权限执行该操作"),
    /** 资源不存在或统一隐藏 */
    NOT_FOUND(404, "资源不存在"),
    /** 状态冲突、名额已满、兼项冲突、版本过期等 */
    CONFLICT(409, "请求与当前状态冲突"),
    /** 内部异常 */
    INTERNAL(500, "系统内部错误"),
    /** Redis 认证依赖不可用 */
    SERVICE_UNAVAILABLE(503, "认证服务暂不可用，请稍后重试");

    private final int code;

    private final String message;

    ResultCode(int code, String message) {
        this.code = code;
        this.message = message;
    }
}
