package com.fu.pets.social.domain.hall;

import java.util.Set;

/**
 * The account-level interest signals that drive the recommend interest score: species owned by the
 * user's pets, species of subscribed channels, and species the user has interacted with (follow /
 * like / comment). All values are canonical {@code Species} names.
 */
public record InterestProfile(
        Set<String> ownedSpecies,
        Set<String> subscribedSpecies,
        Set<String> interactionSpecies) {

    /**
     * Cold start: no interest signal at all.
     */
    public boolean isEmpty() {
        return ownedSpecies.isEmpty() && subscribedSpecies.isEmpty() && interactionSpecies.isEmpty();
    }
}
