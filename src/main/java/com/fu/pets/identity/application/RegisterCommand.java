package com.fu.pets.identity.application;

/**
 * Self-service registration input. Validation of non-blank / password shape happens at the web
 * boundary (bean validation); region-code existence and username uniqueness are checked by the
 * application service.
 */
public record RegisterCommand(
        String username,
        String password,
        String nickname,
        String provinceCode,
        String cityCode,
        String districtCode) {
}
