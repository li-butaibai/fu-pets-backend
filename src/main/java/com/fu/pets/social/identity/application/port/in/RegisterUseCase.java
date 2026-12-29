package com.fu.pets.social.identity.application.port.in;

import com.fu.pets.social.identity.application.RegisterCommand;

/**
 * Inbound port for self-service registration. Registration is a write-only flow: it creates an
 * ENABLED user bound to the preset {@code user} role and does not sign the caller in.
 */
public interface RegisterUseCase {

    void register(RegisterCommand command);
}
