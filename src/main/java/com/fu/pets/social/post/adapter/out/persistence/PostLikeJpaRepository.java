package com.fu.pets.social.post.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PostLikeJpaRepository extends JpaRepository<PostLikeJpaEntity, Long> {

    boolean existsByPostIdAndPetId(Long postId, Long petId);

    void deleteByPostIdAndPetId(Long postId, Long petId);
}
