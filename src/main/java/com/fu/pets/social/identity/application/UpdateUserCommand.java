package com.fu.pets.social.identity.application;

import java.util.List;

/**
 * Admin edit input. {@code username} is optional: when present and different from the stored value
 * the update is rejected with {@code 40908}; the username is otherwise never written.
 */
public record UpdateUserCommand(
        String username,
        String nickname,
        String avatar,
        String phone,
        String email,
        String provinceCode,
        String cityCode,
        String districtCode,
        List<Long> roleIds) {
}
