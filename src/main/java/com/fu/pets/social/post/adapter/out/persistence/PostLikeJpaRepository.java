package com.fu.pets.social.post.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface PostLikeJpaRepository extends JpaRepository<PostLikeJpaEntity, Long> {

    boolean existsByPostIdAndPetId(Long postId, Long petId);

    void deleteByPostIdAndPetId(Long postId, Long petId);

    @Query("select distinct l.postId from PostLikeJpaEntity l where l.petId in :petIds")
    List<Long> findPostIdByPetIdIn(@Param("petIds") Collection<Long> petIds);
}
