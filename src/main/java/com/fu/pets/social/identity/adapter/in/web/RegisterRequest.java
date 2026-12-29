package com.fu.pets.social.identity.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record RegisterRequest(
        @NotBlank(message = "用户名不能为空") String username,
        @NotBlank(message = "密码不能为空")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,}$", message = "密码长度至少 8 位且包含字母和数字")
        String password,
        @NotBlank(message = "昵称不能为空") String nickname,
        @NotBlank(message = "头像不能为空") String avatar,
        @NotBlank(message = "手机号不能为空")
        @Pattern(regexp = "^\\d{11}$", message = "手机号须为 11 位数字")
        String phone,
        @Pattern(regexp = "^$|^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$", message = "邮箱格式不正确")
        String email,
        @NotBlank(message = "省不能为空") String provinceCode,
        @NotBlank(message = "市不能为空") String cityCode,
        @NotBlank(message = "区不能为空") String districtCode) {
}
