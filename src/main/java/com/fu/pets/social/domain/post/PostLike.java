package com.fu.pets.social.domain.post;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;

import java.time.LocalDateTime;

/**
 * Like child entity of the Post aggregate. The unique (post_id, pet_id) constraint backs the
 * idempotent like/unlike toggle.
 */
public class PostLike {

    private Long id;
    private Long postId;
    private Long petId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public PostLike() {
    }

    public static PostLike create(Long postId, Long petId) {
        if (postId == null || petId == null) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        PostLike like = new PostLike();
        like.postId = postId;
        like.petId = petId;
        like.createdAt = LocalDateTime.now();
        like.updatedAt = like.createdAt;
        return like;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPostId() {
        return postId;
    }

    public void setPostId(Long postId) {
        this.postId = postId;
    }

    public Long getPetId() {
        return petId;
    }

    public void setPetId(Long petId) {
        this.petId = petId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
