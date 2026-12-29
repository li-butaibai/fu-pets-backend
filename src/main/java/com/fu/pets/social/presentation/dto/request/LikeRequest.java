package com.fu.pets.social.presentation.dto.request;

/**
 * REST payload for a like toggle; {@code petId} is the acting (current) pet.
 */
public record LikeRequest(Long petId) {
}
