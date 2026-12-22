package com.smartwarehouse.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.smartwarehouse.common.SessionUser;
import com.smartwarehouse.dto.UserCreateRequest;
import com.smartwarehouse.entity.SysUser;

/**
 * 用户与认证 Service
 */
public interface SysUserService extends IService<SysUser> {

    /**
     * 校验用户名口令，成功返回会话用户，失败抛 BusinessException
     */
    SessionUser login(String username, String rawPassword);

    /**
     * 新增用户（口令 BCrypt 加密后入库）
     */
    SysUser createUser(UserCreateRequest req);

    /**
     * 重置口令
     */
    void resetPassword(Long id, String rawPassword);

    /**
     * 启用 / 停用
     */
    void changeStatus(Long id, Integer status);
}