package com.fu.pets.social.pet.application.port.in;

import com.fu.pets.social.pet.application.PetAdminView;

import java.util.List;
import java.util.Optional;

/**
 * Read-only port used by other subdomains (e.g. moderation, hall, admin) to resolve pet facts
 * without crossing into the pet persistence layer. A deleted pet resolves to empty.
 */
public interface PetQuery {

    Optional<Long> findOwnerId(Long petId);

    /**
     * Ids of the NORMAL pets of the given species, used by the hall species feed.
     */
    List<Long> findPetIdsBySpecies(String species);

    /**
     * Admin search / filter over pets (NORMAL and OFFLINE, DELETED excluded), private fields and
     * owner identity included. {@code ownerKeyword} is an exact username or phone; {@code region} /
     * {@code breed} are case-insensitive substrings; {@code species} is an exact enum name.
     */
    List<PetAdminView> listAdminPets(String ownerKeyword, String region, String species, String breed);

    /**
     * Ids of every non-deleted pet owned by the account whose username or phone exactly equals
     * {@code keyword}; empty when no such account exists.
     */
    List<Long> findPetIdsByOwnerKeyword(String keyword);
}
