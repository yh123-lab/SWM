package com.smartwarehouse.common;

import javax.servlet.http.HttpSession;

/**
 * 会话用户读取工具：控制器统一从这里取当前操作人，避免各处重复强转。
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static SessionUser get(HttpSession session) {
        return session == null ? null : (SessionUser) session.getAttribute(SessionUser.SESSION_KEY);
    }

    public static String name(HttpSession session) {
        SessionUser user = get(session);
        if (user == null) {
            return "system";
        }
        return user.getDisplayName() == null ? user.getUsername() : user.getDisplayName();
    }
}