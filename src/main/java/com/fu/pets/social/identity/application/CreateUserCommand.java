package com.fu.pets.social.identity.application;

import java.util.List;

/**
 * Admin-created user input. Region-code existence, username uniqueness and role existence are
 * checked by the application service; non-blank / password shape are checked at the web boundary.
 */
public record CreateUserCommand(
        String username,
        String password,
        String nickname,
        String avatar,
        String phone,
        String email,
        String provinceCode,
        String cityCode,
        String districtCode,
        List<Long> roleIds) {
}
