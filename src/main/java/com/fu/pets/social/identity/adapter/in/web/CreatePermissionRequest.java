package com.fu.pets.social.identity.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreatePermissionRequest(
        @NotBlank(message = "权限点 code 不能为空")
        @Size(max = 50, message = "权限点 code 过长")
        @Pattern(regexp = "^[a-z0-9]+:[a-z0-9]+$", message = "权限点 code 需为小写「资源:动作」格式")
        String code,
        @NotBlank(message = "权限点名称不能为空")
        @Size(max = 50, message = "权限点名称过长")
        String name) {
}
