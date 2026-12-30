package com.fu.pets.social.application.pet.port.out;

import com.fu.pets.social.domain.pet.Pet;
import com.fu.pets.social.domain.pet.PetStatus;
import com.fu.pets.social.domain.pet.Species;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Outbound port for the pet aggregate. Persists the aggregate and its JSON-valued collections.
 */
public interface PetRepository {

    Pet save(Pet pet);

    Pet update(Pet pet);

    Optional<Pet> findById(Long id);

    /**
     * All pets, including soft-deleted ones (callers filter as needed).
     */
    List<Pet> findAll();

    /**
     * All pets owned by the given owner, including soft-deleted ones (callers filter as needed).
     */
    List<Pet> findByOwnerId(Long ownerId);

    List<Pet> findBySpeciesAndStatus(Species species, PetStatus status);

    /**
     * Pets whose id is in {@code ids} and whose status equals {@code status}, used to filter feed
     * authors to NORMAL pets.
     */
    List<Pet> findByIdInAndStatus(Collection<Long> ids, PetStatus status);
}
