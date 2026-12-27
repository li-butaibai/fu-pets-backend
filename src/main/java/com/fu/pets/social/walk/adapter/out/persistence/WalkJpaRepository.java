package com.fu.pets.social.walk.adapter.out.persistence;

import com.fu.pets.social.walk.domain.WalkStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface WalkJpaRepository extends JpaRepository<WalkJpaEntity, Long> {

    List<WalkJpaEntity> findAllByOrderByDateTimeAsc();

    List<WalkJpaEntity> findByStatusIn(Collection<WalkStatus> statuses);

    List<WalkJpaEntity> findByInitiatorPetIdIn(Collection<Long> petIds);

    List<WalkJpaEntity> findByIdIn(Collection<Long> ids);
}
