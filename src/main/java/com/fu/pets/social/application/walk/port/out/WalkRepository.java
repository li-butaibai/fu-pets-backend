package com.fu.pets.social.application.walk.port.out;

import com.fu.pets.social.domain.walk.WalkInvitation;
import com.fu.pets.social.domain.walk.WalkStatus;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Outbound port for the walk aggregate. {@link #findById} hydrates the full aggregate (children
 * included); the list / status-scoped scans return invitation-level aggregates (children empty) for
 * read and timed-state advancement.
 */
public interface WalkRepository {

    WalkInvitation save(WalkInvitation walk);

    WalkInvitation update(WalkInvitation walk);

    Optional<WalkInvitation> findById(Long id);

    List<WalkInvitation> findAll();

    List<WalkInvitation> findByStatusIn(Collection<WalkStatus> statuses);

    List<WalkInvitation> findByInitiatorPetIdIn(Collection<Long> petIds);

    List<WalkInvitation> findBySignupPetIdIn(Collection<Long> petIds);
}
