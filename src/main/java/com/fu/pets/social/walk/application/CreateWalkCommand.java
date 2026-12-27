package com.fu.pets.social.walk.application;

import java.time.LocalDateTime;

/**
 * Command for creating a walk invitation. {@code initiatorPetId} is the acting (current) pet and
 * must be a dog; {@code dateTime} / {@code city} / {@code district} / {@code location} are required,
 * {@code note} / {@code maxPets} are optional (maxPets defaults to 2).
 */
public record CreateWalkCommand(
        Long initiatorPetId,
        LocalDateTime dateTime,
        String city,
        String district,
        String location,
        String note,
        Integer maxPets) {
}
