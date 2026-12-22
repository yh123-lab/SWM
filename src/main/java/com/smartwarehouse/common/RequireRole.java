package com.smartwarehouse.common;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 方法级角色要求。
 *
 * <p>由 {@code AuthInterceptor} 读取：未标注的方法只要求"已登录"，
 * 标注后还要求当前会话用户的角色在 {@link #value()} 之内，否则返回 403。</p>
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequireRole {

    /** 允许访问的角色，如 {"ADMIN", "OPERATOR"} */
    String[] value();
}
