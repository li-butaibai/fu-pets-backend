package com.fu.pets.social.pet.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Raw profile input for creating or editing a pet. Enum-like fields arrive as strings so the domain
 * can map invalid values to a stable error code instead of failing at JSON deserialization.
 */
public record PetDraft(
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
}
