package com.fu.pets.social.breed.adapter.in.web;

/**
 * One breed entry for the species → breed cascade select.
 */
public record BreedResponse(Long id, String species, String groupName, String name, String alias,
                            String popularity) {
}
