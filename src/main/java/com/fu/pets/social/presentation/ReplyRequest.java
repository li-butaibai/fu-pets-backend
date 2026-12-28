package com.fu.pets.social.presentation;

/**
 * REST payload for a one-level reply; {@code petId} is the acting (current) pet.
 */
public record ReplyRequest(Long petId, String content) {
}
