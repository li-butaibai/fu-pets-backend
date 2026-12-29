package com.fu.pets.social.presentation.mapper;

import com.fu.pets.social.application.pet.PetView;
import com.fu.pets.social.presentation.dto.response.PetResponse;

/**
 * Maps the pet profile read model to its REST response DTO. Stateless utility.
 */
public final class PetMapper {

    private PetMapper() {
    }

    public static PetResponse toResponse(PetView view) {
        return new PetResponse(
                view.id(),
                view.species(),
                view.nickname(),
                view.avatarUrl(),
                view.breed(),
                view.birthday(),
                view.gender(),
                view.album(),
                view.hobbies(),
                view.intro(),
                view.neuterVaccine(),
                view.weight(),
                view.adoption(),
                view.city(),
                view.followRequiresApproval(),
                view.status(),
                view.createdAt(),
                view.updatedAt());
    }
}
