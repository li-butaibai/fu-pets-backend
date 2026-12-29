package com.fu.pets.social.identity.application;

import com.fu.pets.social.identity.domain.UserStatus;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Read model for a managed user: identity fields, resolved region names and the roles it is bound to.
 */
public record UserView(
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
        List<RoleView> roles,
        UserStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
