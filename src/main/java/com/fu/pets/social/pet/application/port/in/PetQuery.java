package com.fu.pets.social.pet.application.port.in;

import java.util.Optional;

/**
 * Read-only port used by other subdomains (e.g. moderation) to resolve a pet's owning account
 * without crossing into the pet persistence layer. A deleted pet resolves to empty.
 */
public interface PetQuery {

    Optional<Long> findOwnerId(Long petId);
}
