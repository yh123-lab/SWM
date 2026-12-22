package com.smartwarehouse.common;

/**
 * 业务异常。
 *
 * <p>所有可预期的业务规则失败（库存不足、SKU 重复、状态不合法等）统一抛出本异常，
 * 由 {@link GlobalExceptionHandler} 转换为 {@code Result.fail(code, message)}，
 * 避免控制层与业务层各自拼装错误响应。</p>
 */
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** 业务错误码，默认 400（客户端可纠正的错误） */
    private final int code;

    public BusinessException(String message) {
        this(400, message);
    }

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
