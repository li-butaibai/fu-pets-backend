package com.fu.pets.social.presentation.dto.response;

/**
 * One breed entry for the species → breed cascade select.
 */
public record BreedResponse(Long id, String species, String groupName, String name, String alias,
                            String popularity) {
}
