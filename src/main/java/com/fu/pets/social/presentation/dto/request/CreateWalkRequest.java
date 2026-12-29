package com.fu.pets.social.presentation.dto.request;

import com.fu.pets.social.application.walk.CreateWalkCommand;

import java.time.LocalDateTime;

/**
 * REST payload for creating a walk invitation. {@code petId} is the acting (current) pet and must be
 * a dog; the other required fields mirror the approved AC1.
 */
public record CreateWalkRequest(
        Long petId,
        LocalDateTime dateTime,
        String city,
        String district,
        String location,
        String note,
        Integer maxPets) {

    public CreateWalkCommand toCommand() {
        return new CreateWalkCommand(petId, dateTime, city, district, location, note, maxPets);
    }
}
