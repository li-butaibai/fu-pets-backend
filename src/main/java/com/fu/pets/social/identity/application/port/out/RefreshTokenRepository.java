package com.fu.pets.social.identity.application.port.out;

import com.fu.pets.social.identity.domain.RefreshToken;

import java.util.Optional;

/**
 * Outbound port for persisting opaque refresh tokens (stored as SHA-256 hashes).
 */
public interface RefreshTokenRepository {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    RefreshToken save(RefreshToken token);

    /**
     * Revokes every still-active refresh token of a user (used to kick them out on disable / delete).
     */
    void revokeAllByUserId(Long userId);
}
