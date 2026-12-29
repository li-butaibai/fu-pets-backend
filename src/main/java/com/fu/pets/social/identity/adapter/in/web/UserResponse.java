package com.fu.pets.social.identity.adapter.in.web;

import com.fu.pets.social.identity.application.UserView;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Managed-user view returned by the user-management endpoints.
 */
public record UserResponse(
        Long id,
        String username,
        String nickname,
        String avatar,
        String phone,
        String email,
        String provinceCode,
        String provinceName,
        String cityCode,
        String cityName,
        String districtCode,
        String districtName,
        List<RoleRef> roles,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static UserResponse from(UserView view) {
        return new UserResponse(
                view.id(),
                view.username(),
                view.nickname(),
                view.avatar(),
                view.phone(),
                view.email(),
                view.provinceCode(),
                view.provinceName(),
                view.cityCode(),
                view.cityName(),
                view.districtCode(),
                view.districtName(),
                view.roles().stream().map(role -> new RoleRef(role.id(), role.code(), role.name())).toList(),
                view.status().name(),
                view.createdAt(),
                view.updatedAt()
        );
    }
}
