package com.fu.pets.social.infrastructure.walk;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WalkMessageJpaRepository extends JpaRepository<WalkMessageJpaEntity, Long> {

    List<WalkMessageJpaEntity> findByInvitationIdOrderByIdAsc(Long invitationId);
}
