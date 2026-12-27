package com.fu.pets.social.post.adapter.in.web;

import com.fu.pets.social.post.application.PostView;

import java.time.LocalDateTime;
import java.util.List;

/**
 * REST response for a post.
 */
public record PostResponse(
        Long id,
        Long authorPetId,
        String text,
        List<String> photos,
        String visibility,
        String status,
        int likeCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {

    public static PostResponse from(PostView view) {
        return new PostResponse(
                view.id(),
                view.authorPetId(),
                view.text(),
                view.photos(),
                view.visibility(),
                view.status(),
                view.likeCount(),
                view.createdAt(),
                view.updatedAt());
    }
}
