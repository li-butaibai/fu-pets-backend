package com.fu.pets.social.identity.application;

import java.util.Set;

/**
 * Read model for the current user: identity fields plus the role codes and permission codes
 * aggregated through its roles.
 */
public record UserProfile(
        Long id,
        String username,
        String nickname,
        String avatar,
        Set<String> roles,
        Set<String> permissions) {
}
