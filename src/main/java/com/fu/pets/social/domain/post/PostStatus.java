package com.fu.pets.social.domain.post;

/**
 * Lifecycle status of a post or comment. Soft-deletion uses {@code DELETED} as the terminal state;
 * {@code OFFLINE} is reserved for moderation take-downs.
 */
public enum PostStatus {
    NORMAL,
    DELETED,
    OFFLINE
}
