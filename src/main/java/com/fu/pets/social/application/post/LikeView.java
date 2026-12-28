package com.fu.pets.social.application.post;

/**
 * Read model for the like toggle result: whether the post is now liked and its current count.
 */
public record LikeView(boolean liked, int likeCount) {
}
