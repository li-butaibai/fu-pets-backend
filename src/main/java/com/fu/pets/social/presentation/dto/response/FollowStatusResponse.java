package com.fu.pets.social.presentation.dto.response;

/**
 * REST response for the follow-status read: the current pet's relationship status toward the target
 * pet, reported as NONE when no relationship exists.
 */
public record FollowStatusResponse(String status) {
}
