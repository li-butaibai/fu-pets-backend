package com.fu.pets.social.identity.application.port.in;

import com.fu.pets.social.identity.application.AuthenticatedUser;

import java.util.Optional;

/**
 * Inbound port for assembling a user's current status and aggregated permissions.
 * Empty when the user does not exist or is not enabled.
 */
public interface AuthenticatedUserQuery {

    Optional<AuthenticatedUser> load(Long userId);
}
