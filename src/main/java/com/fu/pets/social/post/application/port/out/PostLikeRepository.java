package com.fu.pets.social.post.application.port.out;

import com.fu.pets.social.post.domain.PostLike;

/**
 * Outbound port for the PostLike child entity.
 */
public interface PostLikeRepository {

    PostLike save(PostLike like);

    void delete(Long postId, Long petId);

    boolean exists(Long postId, Long petId);
}
