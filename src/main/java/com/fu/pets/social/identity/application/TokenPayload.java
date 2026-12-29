package com.fu.pets.social.identity.application;

/**
 * Identity claims carried by a verified access token. Only identity is embedded in the token —
 * status and permissions are re-read from the database on every request.
 */
public record TokenPayload(Long userId, String username, String jti) {
}
