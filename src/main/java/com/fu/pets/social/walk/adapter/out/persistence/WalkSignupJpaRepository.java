package com.fu.pets.social.walk.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WalkSignupJpaRepository extends JpaRepository<WalkSignupJpaEntity, Long> {

    List<WalkSignupJpaEntity> findByInvitationIdOrderByIdAsc(Long invitationId);
}
