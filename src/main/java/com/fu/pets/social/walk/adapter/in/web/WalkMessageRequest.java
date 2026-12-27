package com.fu.pets.social.walk.adapter.in.web;

/**
 * REST payload for posting a message under a walk. {@code petId} is the acting (current) pet.
 */
public record WalkMessageRequest(Long petId, String content) {
}
