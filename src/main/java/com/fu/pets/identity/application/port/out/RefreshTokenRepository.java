package com.fu.pets.identity.application.port.out;

import com.fu.pets.identity.domain.RefreshToken;

import java.util.Optional;

/**
 * Outbound port for persisting opaque refresh tokens (stored as SHA-256 hashes).
 */
public interface RefreshTokenRepository {

    Optional<RefreshToken> findByTokenHash(String tokenHash);

    RefreshToken save(RefreshToken token);
}
