package com.fu.pets.social.application.breed.port.in;

import com.fu.pets.social.domain.breed.Breed;

import java.util.List;

/**
 * Inbound query for the breed master data. A {@code null} / blank {@code species} returns all
 * breeds; otherwise the breeds of that canonical species name.
 */
public interface BreedQuery {

    List<Breed> listBySpecies(String species);
}
