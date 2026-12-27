package com.fu.pets.social.walk.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WalkCheckinJpaRepository extends JpaRepository<WalkCheckinJpaEntity, Long> {

    List<WalkCheckinJpaEntity> findByInvitationIdOrderByIdAsc(Long invitationId);
}
