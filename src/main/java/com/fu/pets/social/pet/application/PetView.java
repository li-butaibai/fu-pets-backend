package com.fu.pets.social.pet.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Read model for a pet profile. Private fields ({@code weight} / {@code neuterVaccine} /
 * {@code adoption}) are populated only for the owner; a non-owner view carries {@code null} there.
 * {@code birthday} is null when the age is unknown.
 */
public record PetView(
        Long id,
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
        Boolean followRequiresApproval,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
