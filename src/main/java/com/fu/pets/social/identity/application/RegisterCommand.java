package com.fu.pets.social.identity.application;

/**
 * Self-service registration input. Validation of non-blank / password shape happens at the web
 * boundary (bean validation); region-code existence and username uniqueness are checked by the
 * application service.
 */
public record RegisterCommand(
        String username,
        String password,
        String nickname,
        String avatar,
        String phone,
        String email,
        String provinceCode,
        String cityCode,
        String districtCode) {
}
