package com.fu.pets.social.presentation.dto.request;

/**
 * REST payload for checking in to a walk. {@code petId} is the acting (current) pet and must be the
 * initiator or a confirmed participant.
 */
public record WalkCheckinRequest(Long petId) {
}
