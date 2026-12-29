package com.fu.pets.social.identity.application.port.in;

import com.fu.pets.social.identity.application.TokenPair;

/**
 * Inbound port for the authentication flows: password login, refresh-token rotation and logout
 * (refresh revocation).
 */
public interface AuthUseCase {

    TokenPair login(String username, String password);

    TokenPair refresh(String refreshToken);

    void logout(String refreshToken);
}
