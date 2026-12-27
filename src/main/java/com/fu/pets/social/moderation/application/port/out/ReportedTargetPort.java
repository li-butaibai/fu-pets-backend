package com.fu.pets.social.moderation.application.port.out;

import com.fu.pets.social.moderation.domain.ReportTargetType;

import java.util.Optional;

/**
 * Decoupled port for operating on a reported target. Implemented by an outbound adapter that
 * delegates to the pet / post / walk application ports, so the moderation service never touches
 * another subdomain's persistence.
 */
public interface ReportedTargetPort {

    /**
     * The owner account id of the given target, empty when the target does not exist (or is deleted).
     */
    Optional<Long> findOwnerAccountId(ReportTargetType type, Long targetId);

    /**
     * Takes the given target OFFLINE. Fails with {@code 10003} when the target does not exist.
     */
    void takeOffline(ReportTargetType type, Long targetId);
}
