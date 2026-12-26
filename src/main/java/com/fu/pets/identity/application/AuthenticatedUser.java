package com.fu.pets.identity.application;

import com.fu.pets.identity.domain.UserStatus;

import java.util.Set;

/**
 * Read model assembled per request for a user: current status plus the permission codes
 * aggregated through its roles.
 */
public record AuthenticatedUser(Long userId, String username, UserStatus status, Set<String> permissions) {
}
