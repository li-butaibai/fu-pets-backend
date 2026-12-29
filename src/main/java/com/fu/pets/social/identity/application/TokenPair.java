package com.fu.pets.social.identity.application;

/**
 * The access / refresh token pair returned by login and refresh.
 */
public record TokenPair(String accessToken, String refreshToken) {
}
