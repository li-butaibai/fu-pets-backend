package com.fu.pets.social.breed.application.port.in;

import com.fu.pets.social.breed.domain.Breed;

import java.util.List;

/**
 * Inbound query for the breed master data. A {@code null} / blank {@code species} returns all
 * breeds; otherwise the breeds of that canonical species name.
 */
public interface BreedQuery {

    List<Breed> listBySpecies(String species);
}
