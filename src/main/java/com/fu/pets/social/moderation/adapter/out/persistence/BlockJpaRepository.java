package com.fu.pets.social.moderation.adapter.out.persistence;

import com.fu.pets.social.moderation.domain.BlockStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BlockJpaRepository extends JpaRepository<BlockJpaEntity, Long> {

    boolean existsByBlockerIdAndStatusAndTargetPetId(Long blockerId, BlockStatus status, Long targetPetId);

    boolean existsByBlockerIdAndStatusAndTargetAccountId(Long blockerId, BlockStatus status, Long targetAccountId);
}
