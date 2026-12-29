package com.fu.pets.social.identity.application.port.in;

import com.fu.pets.social.identity.application.TokenPayload;

import java.util.Optional;

/**
 * Inbound port for issuing and verifying access tokens.
 */
public interface TokenService {

    String issueAccessToken(Long userId, String username);

    Optional<TokenPayload> verifyAccessToken(String token);
}
