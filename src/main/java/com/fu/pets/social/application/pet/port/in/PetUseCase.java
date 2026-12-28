package com.fu.pets.social.application.pet.port.in;

import com.fu.pets.social.application.pet.PetView;
import com.fu.pets.social.domain.pet.PetDraft;

import java.util.List;

/**
 * Inbound port for pet profile management: create, list, view, edit, delete and switch the current
 * pet. All mutating operations are owner-scoped and re-validate ownership.
 */
public interface PetUseCase {

    PetView createPet(Long ownerId, PetDraft draft);

    List<PetView> listMyPets(Long ownerId);

    PetView getPet(Long petId, Long viewerId);

    PetView updatePet(Long ownerId, Long petId, PetDraft draft);

    void deletePet(Long ownerId, Long petId, boolean current);

    PetView switchPet(Long ownerId, Long petId);
}
