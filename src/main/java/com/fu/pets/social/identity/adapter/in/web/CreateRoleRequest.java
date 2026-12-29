package com.fu.pets.social.identity.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record CreateRoleRequest(
        @NotBlank(message = "角色 code 不能为空")
        @Size(max = 50, message = "角色 code 过长")
        @Pattern(regexp = "^[a-z0-9]+$", message = "角色 code 需为小写英文或数字")
        String code,
        @NotBlank(message = "角色名称不能为空")
        @Size(max = 50, message = "角色名称过长")
        String name,
        Set<Long> permissionIds) {
}
