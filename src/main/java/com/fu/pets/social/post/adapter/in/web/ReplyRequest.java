package com.fu.pets.social.post.adapter.in.web;

/**
 * REST payload for a one-level reply; {@code petId} is the acting (current) pet.
 */
public record ReplyRequest(Long petId, String content) {
}
