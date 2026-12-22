package com.smartwarehouse.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartwarehouse.common.RequireRole;
import com.smartwarehouse.common.Result;
import com.smartwarehouse.dto.UserCreateRequest;
import com.smartwarehouse.entity.SysUser;
import com.smartwarehouse.service.SysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;
import java.util.List;

/**
 * 用户管理 Controller（仅 ADMIN）
 */
@RestController
@RequestMapping("/api/user")
@RequireRole("ADMIN")
public class UserController {

    @Autowired
    private SysUserService sysUserService;

    @GetMapping("/list")
    public Result<List<SysUser>> list() {
        return Result.success(sysUserService.list(
                new LambdaQueryWrapper<SysUser>().orderByAsc(SysUser::getId)));
    }

    @PostMapping
    public Result<SysUser> create(@Valid @RequestBody UserCreateRequest request) {
        return Result.success(sysUserService.createUser(request));
    }

    @PutMapping("/{id}/status")
    public Result<Void> changeStatus(@PathVariable Long id, @RequestParam Integer status) {
        sysUserService.changeStatus(id, status);
        return Result.success();
    }

    @PutMapping("/{id}/password")
    public Result<Void> resetPassword(@PathVariable Long id, @RequestParam String password) {
        sysUserService.resetPassword(id, password);
        return Result.success();
    }
}