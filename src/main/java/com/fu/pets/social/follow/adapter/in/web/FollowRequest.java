package com.fu.pets.social.follow.adapter.in.web;

/**
 * REST payload for following a target pet. {@code petId} is the acting (current) pet, re-validated
 * against the authenticated account by the application layer.
 */
public record FollowRequest(Long petId) {
}
