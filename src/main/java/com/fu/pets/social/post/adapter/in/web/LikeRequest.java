package com.fu.pets.social.post.adapter.in.web;

/**
 * REST payload for a like toggle; {@code petId} is the acting (current) pet.
 */
public record LikeRequest(Long petId) {
}
