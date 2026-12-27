package com.fu.pets.social.pet.application.port.in;

import java.util.List;
import java.util.Optional;

/**
 * Read-only port used by other subdomains (e.g. moderation, hall) to resolve pet facts without
 * crossing into the pet persistence layer. A deleted pet resolves to empty.
 */
public interface PetQuery {

    Optional<Long> findOwnerId(Long petId);

    /**
     * Ids of the NORMAL pets of the given species, used by the hall species feed.
     */
    List<Long> findPetIdsBySpecies(String species);
}
