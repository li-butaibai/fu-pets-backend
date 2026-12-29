package com.fu.pets.social.identity.domain;

/**
 * A business validation failed that bean validation cannot express (e.g. an unknown region code,
 * an unknown role, an operation on a soft-deleted account). Maps to {@code 40001}.
 */
public class RegistrationValidationException extends RuntimeException {

    public RegistrationValidationException(String message) {
        super(message);
    }
}
