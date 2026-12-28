package com.fu.pets.social.breed.application.port.out;

import com.fu.pets.social.breed.domain.Breed;

import java.util.List;

/**
 * Outbound port for the breed master data, ordered by seed order (id ascending).
 */
public interface BreedRepository {

    /**
     * Breeds of {@code species}; a {@code null} / blank value returns all breeds.
     */
    List<Breed> findBySpecies(String species);
}
