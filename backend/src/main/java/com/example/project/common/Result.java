package com.example.project.common;

import lombok.Data;

import java.io.Serializable;

/**
 * 统一响应结构 {code, message, data}，HTTP 状态码与 code 严格一致。
 */
@Data
public class Result implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 业务状态码，与 HTTP 状态一致 */
    private Integer code;

    /** 提示消息 */
    private String message;

    /** 业务数据，可为 null */
    private Object data;

    public Result() {
    }

    public Result(Integer code, String message, Object data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    /** 成功（默认消息 success） */
    public static Result ok(Object data) {
        return new Result(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getMessage(), data);
    }

    /** 成功并携带自定义消息 */
    public static Result ok(String message, Object data) {
        return new Result(ResultCode.SUCCESS.getCode(), message, data);
    }

    /** 失败 */
    public static Result fail(ResultCode resultCode) {
        return new Result(resultCode.getCode(), resultCode.getMessage(), null);
    }

    /** 失败并携带自定义消息 */
    public static Result fail(ResultCode resultCode, String message) {
        return new Result(resultCode.getCode(), message, null);
    }

    /** 失败并携带自定义码与消息 */
    public static Result fail(int code, String message) {
        return new Result(code, message, null);
    }
}
