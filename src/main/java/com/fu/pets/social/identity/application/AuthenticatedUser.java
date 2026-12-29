package com.fu.pets.social.identity.application;

import com.fu.pets.social.identity.domain.UserStatus;

import java.util.Set;

/**
 * Read model assembled per request for a user: current status plus the permission codes
 * aggregated through its roles.
 */
public record AuthenticatedUser(Long userId, String username, UserStatus status, Set<String> permissions) {
}
