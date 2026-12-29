package com.fu.pets.social.presentation.dto.response;

/**
 * REST response for the like toggle result.
 */
public record LikeResponse(boolean liked, int likeCount) {
}
