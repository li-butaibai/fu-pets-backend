package com.fu.pets.identity.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record RegisterRequest(
        @NotBlank(message = "用户名不能为空") String username,
        @NotBlank(message = "密码不能为空")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,}$", message = "密码长度至少 8 位且包含字母和数字")
        String password,
        @NotBlank(message = "昵称不能为空") String nickname,
        @NotBlank(message = "省不能为空") String provinceCode,
        @NotBlank(message = "市不能为空") String cityCode,
        @NotBlank(message = "区不能为空") String districtCode) {
}
