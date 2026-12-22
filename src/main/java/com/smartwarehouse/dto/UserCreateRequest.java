package com.smartwarehouse.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

/**
 * 新增用户请求
 */
@Data
public class UserCreateRequest {

    @NotBlank(message = "用户名不能为空")
    @Pattern(regexp = "^[A-Za-z0-9_]{3,20}$", message = "用户名须为3-20位字母、数字或下划线")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 32, message = "密码长度须为6-32位")
    private String password;

    @NotBlank(message = "显示名不能为空")
    private String displayName;

    /** ADMIN / OPERATOR / VIEWER */
    @Pattern(regexp = "^(ADMIN|OPERATOR|VIEWER)$", message = "角色只能是 ADMIN、OPERATOR 或 VIEWER")
    private String role;
}