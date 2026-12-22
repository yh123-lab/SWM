package com.smartwarehouse.common;

import lombok.Data;

import java.io.Serializable;

/**
 * 会话中保存的登录用户快照（不含口令），避免把整条用户记录放进 HttpSession。
 */
@Data
public class SessionUser implements Serializable {

    private static final long serialVersionUID = 1L;

    /** HttpSession 中的属性名，登录、拦截器、注销共用 */
    public static final String SESSION_KEY = "LOGIN_USER";

    private Long id;
    private String username;
    private String displayName;
    /** ADMIN 系统管理员 / OPERATOR 仓管员 / VIEWER 查询员 */
    private String role;

    public boolean hasRole(String... roles) {
        if (roles == null || roles.length == 0) {
            return true;
        }
        for (String r : roles) {
            if (r != null && r.equalsIgnoreCase(this.role)) {
                return true;
            }
        }
        return false;
    }
}
