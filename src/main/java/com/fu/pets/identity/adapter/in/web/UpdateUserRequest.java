package com.fu.pets.identity.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record UpdateUserRequest(
        String username,
        @NotBlank(message = "昵称不能为空")
        @Size(max = 50, message = "昵称过长")
        String nickname,
        String avatar,
        String phone,
        String email,
        @NotBlank(message = "省不能为空") String provinceCode,
        @NotBlank(message = "市不能为空") String cityCode,
        @NotBlank(message = "区不能为空") String districtCode,
        @NotEmpty(message = "请至少分配一个角色") List<Long> roleIds) {
}
