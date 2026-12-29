package com.fu.pets.social.presentation.dto.request;

/**
 * REST payload for posting a message under a walk. {@code petId} is the acting (current) pet.
 */
public record WalkMessageRequest(Long petId, String content) {
}
