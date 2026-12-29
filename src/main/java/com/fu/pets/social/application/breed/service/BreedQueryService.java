package com.fu.pets.social.application.breed.service;

import com.fu.pets.social.application.breed.port.in.BreedQuery;
import com.fu.pets.social.application.breed.port.out.BreedRepository;
import com.fu.pets.social.domain.breed.Breed;
import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import com.fu.pets.social.domain.pet.Species;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Thin read-only query service for the breed master data. A blank species returns all breeds; a
 * non-blank species is canonicalized against the ten {@link Species} values, and an unknown value
 * maps to the stable 10004 parameter error (same as the hall species parsing).
 */
@Service
public class BreedQueryService implements BreedQuery {

    private final BreedRepository breedRepository;

    public BreedQueryService(BreedRepository breedRepository) {
        this.breedRepository = breedRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Breed> listBySpecies(String species) {
        return breedRepository.findBySpecies(canonicalSpecies(species));
    }

    private String canonicalSpecies(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Species.valueOf(raw.trim().toUpperCase(Locale.ROOT)).name();
        } catch (IllegalArgumentException e) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
    }
}
