package com.smartwarehouse.interceptor;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartwarehouse.common.RequireRole;
import com.smartwarehouse.common.Result;
import com.smartwarehouse.common.SessionUser;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.PrintWriter;

/**
 * 登录与角色拦截器。
 *
 * <p>拦截范围是 {@code /api/**}，登录接口本身放行。未登录返回 401，
 * 已登录但角色不满足 {@link RequireRole} 返回 403，两者都使用统一的
 * {@link Result} 结构，前端只需判断 code。</p>
 */
public class AuthInterceptor implements HandlerInterceptor {

    private final ObjectMapper objectMapper;

    public AuthInterceptor(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        if (!(handler instanceof HandlerMethod)) {
            return true;
        }
        HandlerMethod handlerMethod = (HandlerMethod) handler;
        if (request.getRequestURI().endsWith("/api/auth/login")) {
            return true;
        }

        HttpSession session = request.getSession(false);
        SessionUser user = session == null
                ? null : (SessionUser) session.getAttribute(SessionUser.SESSION_KEY);
        if (user == null) {
            write(response, 401, "未登录或会话已过期，请重新登录");
            return false;
        }

        RequireRole requireRole = handlerMethod.getMethodAnnotation(RequireRole.class);
        if (requireRole == null) {
            requireRole = handlerMethod.getBeanType().getAnnotation(RequireRole.class);
        }
        if (requireRole != null && !user.hasRole(requireRole.value())) {
            write(response, 403, "无权执行该操作，当前角色：" + user.getRole());
            return false;
        }
        return true;
    }

    private void write(HttpServletResponse response, int code, String message) throws Exception {
        response.setStatus(code);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        try (PrintWriter writer = response.getWriter()) {
            writer.write(objectMapper.writeValueAsString(Result.fail(code, message)));
        }
    }
}