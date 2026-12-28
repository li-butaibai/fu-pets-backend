package com.fu.pets.social.application.post.port.out;

import com.fu.pets.social.domain.post.PostLike;

import java.util.Collection;
import java.util.List;

/**
 * Outbound port for the PostLike child entity.
 */
public interface PostLikeRepository {

    PostLike save(PostLike like);

    void delete(Long postId, Long petId);

    boolean exists(Long postId, Long petId);

    /**
     * Distinct post ids liked by any of the given pets.
     */
    List<Long> findPostIdsByPetIdIn(Collection<Long> petIds);
}
