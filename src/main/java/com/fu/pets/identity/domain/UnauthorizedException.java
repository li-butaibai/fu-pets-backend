package com.fu.pets.identity.domain;

/**
 * The caller is not (or no longer) authenticated. Maps to {@code 40101}.
 */
public class UnauthorizedException extends RuntimeException {

    public UnauthorizedException() {
        super("Unauthorized");
    }
}
