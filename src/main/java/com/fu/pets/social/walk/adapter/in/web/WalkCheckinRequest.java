package com.fu.pets.social.walk.adapter.in.web;

/**
 * REST payload for checking in to a walk. {@code petId} is the acting (current) pet and must be the
 * initiator or a confirmed participant.
 */
public record WalkCheckinRequest(Long petId) {
}
