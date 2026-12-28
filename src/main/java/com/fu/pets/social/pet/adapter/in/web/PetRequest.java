package com.fu.pets.social.pet.adapter.in.web;

import com.fu.pets.social.pet.domain.PetDraft;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * REST payload for creating or editing a pet. Enum-like fields are strings so the domain can map
 * invalid values to a stable error code. {@code birthday} is an optional {@code YYYY-MM-DD} date
 * (null = unknown).
 */
public record PetRequest(
        String species,
        String nickname,
        String avatarUrl,
        String breed,
        LocalDate birthday,
        String gender,
        List<String> album,
        List<String> hobbies,
        String intro,
        String neuterVaccine,
        BigDecimal weight,
        String adoption,
        String city,
        Boolean followRequiresApproval) {

    public PetDraft toDraft() {
        return new PetDraft(
                species,
                nickname,
                avatarUrl,
                breed,
                birthday,
                gender,
                album,
                hobbies,
                intro,
                neuterVaccine,
                weight,
                adoption,
                city,
                followRequiresApproval);
    }
}
