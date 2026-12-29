package com.fu.pets.social.identity.adapter.in.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CreateUserRequest(
        @NotBlank(message = "用户名不能为空")
        @Size(max = 50, message = "用户名过长")
        String username,
        @NotBlank(message = "密码不能为空")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,}$", message = "密码长度至少 8 位且包含字母和数字")
        String password,
        @NotBlank(message = "昵称不能为空")
        @Size(max = 50, message = "昵称过长")
        String nickname,
        @NotBlank(message = "头像不能为空") String avatar,
        @NotBlank(message = "手机号不能为空")
        @Pattern(regexp = "^\\d{11}$", message = "手机号须为 11 位数字")
        String phone,
        @Pattern(regexp = "^$|^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$", message = "邮箱格式不正确")
        String email,
        @NotBlank(message = "省不能为空") String provinceCode,
        @NotBlank(message = "市不能为空") String cityCode,
        @NotBlank(message = "区不能为空") String districtCode,
        @NotEmpty(message = "请至少分配一个角色") List<Long> roleIds) {
}
