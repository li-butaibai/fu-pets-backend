package com.fu.pets.social.post.adapter.out.persistence;

import com.fu.pets.social.post.domain.PostStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface CommentJpaRepository extends JpaRepository<CommentJpaEntity, Long> {

    @Query("select c.postId, count(c) from CommentJpaEntity c "
            + "where c.postId in :postIds and c.status = :status group by c.postId")
    List<Object[]> countByPostIdIn(@Param("postIds") Collection<Long> postIds, @Param("status") PostStatus status);

    @Query("select distinct c.postId from CommentJpaEntity c "
            + "where c.authorPetId in :authorPetIds and c.status = :status")
    List<Long> findPostIdByAuthorPetIdIn(@Param("authorPetIds") Collection<Long> authorPetIds,
                                         @Param("status") PostStatus status);

    List<CommentJpaEntity> findByPostIdAndStatusOrderByCreatedAtAsc(Long postId, PostStatus status);
}
