package com.fu.pets.social.presentation.mapper;

import com.fu.pets.social.application.post.CommentView;
import com.fu.pets.social.presentation.dto.response.CommentResponse;

/**
 * Maps the comment / reply read model to its REST response DTO. Stateless utility.
 */
public final class CommentMapper {

    private CommentMapper() {
    }

    public static CommentResponse toResponse(CommentView view) {
        return new CommentResponse(
                view.id(),
                view.postId(),
                view.authorPetId(),
                view.parentId(),
                view.content(),
                view.createdAt());
    }
}
