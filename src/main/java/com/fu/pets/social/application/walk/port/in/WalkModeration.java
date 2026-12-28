package com.fu.pets.social.application.walk.port.in;

import java.util.Optional;

/**
 * Moderation-facing port consumed by the report flow: resolve the walk initiator's owner account
 * (for a ban) and take the walk OFFLINE.
 */
public interface WalkModeration {

    Optional<Long> findOwnerAccountId(Long walkId);

    void takeOffline(Long walkId);
}
