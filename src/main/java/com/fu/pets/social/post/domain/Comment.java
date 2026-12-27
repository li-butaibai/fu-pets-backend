package com.fu.pets.social.post.domain;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;

import java.time.LocalDateTime;

/**
 * Comment child entity of the Post aggregate. Content is required and at most 500 characters; a
 * non-null {@code parentId} marks a one-level reply, a null {@code parentId} marks a top-level
 * comment.
 */
public class Comment {

    private static final int CONTENT_MAX = 500;

    private Long id;
    private Long postId;
    private Long authorPetId;
    private Long parentId;
    private String content;
    private PostStatus status = PostStatus.NORMAL;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Comment() {
    }

    public static Comment create(Long postId, Long authorPetId, Long parentId, String content) {
        if (postId == null || authorPetId == null) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        String normalized = blankToNull(content);
        if (normalized == null) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        if (normalized.length() > CONTENT_MAX) {
            throw new SocialException(SocialErrorCode.COMMENT_TOO_LONG);
        }
        Comment comment = new Comment();
        comment.postId = postId;
        comment.authorPetId = authorPetId;
        comment.parentId = parentId;
        comment.content = normalized;
        comment.status = PostStatus.NORMAL;
        comment.createdAt = LocalDateTime.now();
        comment.updatedAt = comment.createdAt;
        return comment;
    }

    public void markDeleted() {
        this.status = PostStatus.DELETED;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isDeleted() {
        return status == PostStatus.DELETED;
    }

    public boolean isAuthoredBy(Long petId) {
        return petId != null && petId.equals(this.authorPetId);
    }

    public boolean isReply() {
        return parentId != null;
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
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

    public Long getAuthorPetId() {
        return authorPetId;
    }

    public void setAuthorPetId(Long authorPetId) {
        this.authorPetId = authorPetId;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public PostStatus getStatus() {
        return status;
    }

    public void setStatus(PostStatus status) {
        this.status = status;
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
