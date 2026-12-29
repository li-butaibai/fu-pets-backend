package com.fu.pets.social.presentation.mapper;

import com.fu.pets.social.domain.breed.Breed;
import com.fu.pets.social.presentation.dto.response.BreedResponse;

/**
 * Maps the breed master-data entry to its REST response DTO. Stateless utility.
 */
public final class BreedMapper {

    private BreedMapper() {
    }

    public static BreedResponse toResponse(Breed breed) {
        return new BreedResponse(
                breed.getId(),
                breed.getSpecies(),
                breed.getGroupName(),
                breed.getName(),
                breed.getAlias(),
                breed.getPopularity());
    }
}
