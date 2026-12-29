package com.fu.pets.social.presentation.dto.request;

/**
 * REST payload for a top-level comment; {@code petId} is the acting (current) pet.
 */
public record CommentRequest(Long petId, String content) {
}
