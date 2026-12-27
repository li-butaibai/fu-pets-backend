package com.fu.pets.social.moderation.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportJpaRepository extends JpaRepository<ReportJpaEntity, Long> {
}
