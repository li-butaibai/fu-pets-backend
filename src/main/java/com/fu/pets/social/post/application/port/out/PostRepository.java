package com.fu.pets.social.post.application.port.out;

import com.fu.pets.social.post.domain.Post;

import java.util.Optional;

/**
 * Outbound port for the Post aggregate.
 */
public interface PostRepository {

    Post save(Post post);

    Post update(Post post);

    Optional<Post> findById(Long id);
}
