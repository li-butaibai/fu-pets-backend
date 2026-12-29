package com.fu.pets.social.presentation.mapper;

import com.fu.pets.social.application.post.LikeView;
import com.fu.pets.social.presentation.dto.response.LikeResponse;

/**
 * Maps the like toggle result to its REST response DTO. Stateless utility.
 */
public final class LikeMapper {

    private LikeMapper() {
    }

    public static LikeResponse toResponse(LikeView view) {
        return new LikeResponse(view.liked(), view.likeCount());
    }
}
