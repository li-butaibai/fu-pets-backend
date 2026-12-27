package com.fu.pets.social.post.adapter.out.persistence;

import com.fu.pets.social.post.domain.PostStatus;
import com.fu.pets.social.post.domain.Visibility;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface PostJpaRepository extends JpaRepository<PostJpaEntity, Long> {

    List<PostJpaEntity> findByAuthorPetIdInAndStatusAndVisibilityInOrderByCreatedAtDesc(
            Collection<Long> authorPetIds, PostStatus status, Collection<Visibility> visibilities);
}
