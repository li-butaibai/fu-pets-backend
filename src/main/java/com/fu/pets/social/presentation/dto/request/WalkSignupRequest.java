package com.fu.pets.social.presentation.dto.request;

/**
 * REST payload for signing a pet up to a walk. {@code petId} is the acting (current) pet,
 * re-validated against the authenticated account by the application layer.
 */
public record WalkSignupRequest(Long petId) {
}
