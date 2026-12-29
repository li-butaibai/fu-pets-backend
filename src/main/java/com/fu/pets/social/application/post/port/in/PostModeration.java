package com.fu.pets.social.application.post.port.in;

import java.util.Optional;

/**
 * Moderation-facing port consumed by the report flow: resolve the post author's owner account (for a
 * ban) and take the post OFFLINE.
 */
public interface PostModeration {

    Optional<Long> findOwnerAccountId(Long postId);

    void takeOffline(Long postId);
}
