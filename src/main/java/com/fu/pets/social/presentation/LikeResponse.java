package com.fu.pets.social.presentation;

import com.fu.pets.social.application.post.LikeView;

/**
 * REST response for the like toggle result.
 */
public record LikeResponse(boolean liked, int likeCount) {

    public static LikeResponse from(LikeView view) {
        return new LikeResponse(view.liked(), view.likeCount());
    }
}
