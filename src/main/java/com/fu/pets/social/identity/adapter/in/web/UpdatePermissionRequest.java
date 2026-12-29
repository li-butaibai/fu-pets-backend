package com.fu.pets.social.identity.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdatePermissionRequest(
        @NotBlank(message = "权限点名称不能为空")
        @Size(max = 50, message = "权限点名称过长")
        String name) {
}
