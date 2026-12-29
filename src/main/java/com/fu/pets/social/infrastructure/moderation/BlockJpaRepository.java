package com.fu.pets.social.infrastructure.moderation;

import com.fu.pets.social.domain.moderation.BlockStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BlockJpaRepository extends JpaRepository<BlockJpaEntity, Long> {

    boolean existsByBlockerIdAndStatusAndTargetPetId(Long blockerId, BlockStatus status, Long targetPetId);

    boolean existsByBlockerIdAndStatusAndTargetAccountId(Long blockerId, BlockStatus status, Long targetAccountId);
}
