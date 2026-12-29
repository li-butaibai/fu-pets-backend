package com.fu.pets.social.identity.application.port.in;

import com.fu.pets.social.identity.application.UserProfile;

import java.util.Optional;

/**
 * Inbound port for assembling the current user's profile (identity + aggregated roles/permissions).
 * Empty when the user does not exist or is not enabled.
 */
public interface UserProfileQuery {

    Optional<UserProfile> loadProfile(Long userId);
}
