package com.fu.pets.social.identity.domain;

/**
 * A refresh token is unknown, already revoked or expired. Maps to {@code 40102}.
 */
public class InvalidRefreshTokenException extends RuntimeException {

    public InvalidRefreshTokenException() {
        super("Invalid refresh token");
    }
}
