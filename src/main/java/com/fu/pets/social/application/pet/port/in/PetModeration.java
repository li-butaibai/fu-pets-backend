package com.fu.pets.social.application.pet.port.in;

/**
 * Moderation-facing port consumed by the report flow to take a pet OFFLINE. Owner resolution stays
 * on the existing {@link PetQuery}.
 */
public interface PetModeration {

    void takeOffline(Long petId);
}
