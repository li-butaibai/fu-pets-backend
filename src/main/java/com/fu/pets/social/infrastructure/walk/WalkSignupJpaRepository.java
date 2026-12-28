package com.fu.pets.social.infrastructure.walk;

import com.fu.pets.social.domain.walk.WalkSignupStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface WalkSignupJpaRepository extends JpaRepository<WalkSignupJpaEntity, Long> {

    List<WalkSignupJpaEntity> findByInvitationIdOrderByIdAsc(Long invitationId);

    List<WalkSignupJpaEntity> findByPetIdInAndStatusIn(Collection<Long> petIds,
                                                       Collection<WalkSignupStatus> statuses);
}
