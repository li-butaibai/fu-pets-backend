package com.fu.pets.social.infrastructure.walk;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WalkCheckinJpaRepository extends JpaRepository<WalkCheckinJpaEntity, Long> {

    List<WalkCheckinJpaEntity> findByInvitationIdOrderByIdAsc(Long invitationId);
}
