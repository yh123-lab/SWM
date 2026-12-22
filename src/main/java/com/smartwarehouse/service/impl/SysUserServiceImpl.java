package com.smartwarehouse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.smartwarehouse.common.BusinessException;
import com.smartwarehouse.common.SessionUser;
import com.smartwarehouse.dto.UserCreateRequest;
import com.smartwarehouse.entity.SysUser;
import com.smartwarehouse.mapper.SysUserMapper;
import com.smartwarehouse.service.SysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 用户与认证 Service 实现。
 *
 * <p>口令不明文入库：新增与重置都经 {@link PasswordEncoder}（BCrypt）摘要。
 * 登录失败统一提示"用户名或密码错误"，不区分账号是否存在，避免用户名枚举。</p>
 */
@Service
public class SysUserServiceImpl extends ServiceImpl<SysUserMapper, SysUser> implements SysUserService {

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public SessionUser login(String username, String rawPassword) {
        if (!StringUtils.hasText(username) || !StringUtils.hasText(rawPassword)) {
            throw new BusinessException(400, "用户名和密码不能为空");
        }
        SysUser user = getOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username.trim()));
        if (user == null || !passwordEncoder.matches(rawPassword, user.getPassword())) {
            throw new BusinessException(401, "用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException(403, "账号已停用，请联系管理员");
        }
        SessionUser sessionUser = new SessionUser();
        sessionUser.setId(user.getId());
        sessionUser.setUsername(user.getUsername());
        sessionUser.setDisplayName(StringUtils.hasText(user.getDisplayName())
                ? user.getDisplayName() : user.getUsername());
        sessionUser.setRole(user.getRole());
        return sessionUser;
    }

    @Override
    public SysUser createUser(UserCreateRequest req) {
        long exists = count(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, req.getUsername().trim()));
        if (exists > 0) {
            throw new BusinessException("用户名已存在：" + req.getUsername());
        }
        SysUser user = new SysUser();
        user.setUsername(req.getUsername().trim());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setDisplayName(req.getDisplayName().trim());
        user.setRole(req.getRole());
        user.setStatus(1);
        save(user);
        return user;
    }

    @Override
    public void resetPassword(Long id, String rawPassword) {
        if (!StringUtils.hasText(rawPassword) || rawPassword.length() < 6) {
            throw new BusinessException("密码长度不能少于 6 位");
        }
        SysUser user = getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        SysUser update = new SysUser();
        update.setId(id);
        update.setPassword(passwordEncoder.encode(rawPassword));
        updateById(update);
    }

    @Override
    public void changeStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("状态只能是 0（停用）或 1（正常）");
        }
        SysUser user = getById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        SysUser update = new SysUser();
        update.setId(id);
        update.setStatus(status);
        updateById(update);
    }
}
