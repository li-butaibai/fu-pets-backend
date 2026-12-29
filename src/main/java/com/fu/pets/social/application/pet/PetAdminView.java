package com.fu.pets.social.application.pet;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Admin-facing read model for a pet: every field (the private {@code neuterVaccine} / {@code weight}
 * / {@code adoption} included) plus the owner identity, so the admin list shows full content and
 * whose pet it is.
 */
public record PetAdminView(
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
        Long ownerId,
        String ownerUsername,
        String ownerPhone,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
