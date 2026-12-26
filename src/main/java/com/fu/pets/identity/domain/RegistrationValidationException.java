package com.fu.pets.identity.domain;

/**
 * A registration field failed a business validation that bean validation cannot express
 * (e.g. an unknown region code). Maps to {@code 40001}.
 */
public class RegistrationValidationException extends RuntimeException {

    public RegistrationValidationException(String message) {
        super(message);
    }
}
