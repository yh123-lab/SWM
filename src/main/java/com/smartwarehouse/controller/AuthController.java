package com.smartwarehouse.controller;

import com.smartwarehouse.common.CurrentUser;
import com.smartwarehouse.common.Result;
import com.smartwarehouse.common.SessionUser;
import com.smartwarehouse.dto.LoginRequest;
import com.smartwarehouse.service.SysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import javax.validation.Valid;

/**
 * 认证 Controller：登录写入 Session，注销销毁 Session。
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private SysUserService sysUserService;

    @PostMapping("/login")
    public Result<SessionUser> login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        SessionUser user = sysUserService.login(request.getUsername(), request.getPassword());
        // 防会话固定攻击：登录成功后废弃旧会话，重新签发一个
        HttpSession old = httpRequest.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        HttpSession session = httpRequest.getSession(true);
        session.setAttribute(SessionUser.SESSION_KEY, user);
        session.setMaxInactiveInterval(30 * 60);
        return Result.success(user);
    }

    @GetMapping("/me")
    public Result<SessionUser> me(HttpSession session) {
        return Result.success(CurrentUser.get(session));
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpSession session) {
        session.invalidate();
        return Result.success();
    }
}