package com.fu.pets.social.pet.adapter.in.web;

import com.fu.pets.social.pet.application.PetView;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * REST response for a pet profile. Private fields are {@code null} for a non-owner view. The age is
 * derived by the frontend from {@code birthday} (null = unknown).
 */
public record PetResponse(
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

    public static PetResponse from(PetView view) {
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
