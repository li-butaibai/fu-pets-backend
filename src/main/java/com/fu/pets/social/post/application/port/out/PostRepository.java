package com.fu.pets.social.post.application.port.out;

import com.fu.pets.social.post.domain.Post;
import com.fu.pets.social.post.domain.PostStatus;
import com.fu.pets.social.post.domain.Visibility;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Outbound port for the Post aggregate.
 */
public interface PostRepository {

    Post save(Post post);

    Post update(Post post);

    Optional<Post> findById(Long id);

    List<Post> findByAuthorPetIdInAndStatusAndVisibilityInOrderByCreatedAtDesc(
            Collection<Long> authorPetIds, PostStatus status, Collection<Visibility> visibilities);

    /**
     * Distinct author pet ids of the posts with the given ids, used to resolve the interaction-history
     * signal without loading full posts.
     */
    List<Long> findAuthorPetIdsByIdIn(Collection<Long> postIds);
}
