package com.fu.pets.social.presentation.mapper;

import com.fu.pets.social.application.post.PostView;
import com.fu.pets.social.presentation.dto.response.PostResponse;

/**
 * Maps the post read model to its REST response DTO. Stateless utility.
 */
public final class PostMapper {

    private PostMapper() {
    }

    public static PostResponse toResponse(PostView view) {
        return new PostResponse(
                view.id(),
                view.authorPetId(),
                view.text(),
                view.photos(),
                view.visibility(),
                view.status(),
                view.likeCount(),
                view.createdAt(),
                view.updatedAt(),
                view.liked(),
                view.followed());
    }
}
