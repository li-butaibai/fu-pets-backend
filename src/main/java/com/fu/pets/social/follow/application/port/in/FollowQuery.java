package com.fu.pets.social.follow.application.port.in;

import java.util.List;

/**
 * Read-only port used by other subdomains (the hall follow feed) to resolve the pets a given pet
 * follows, without crossing into the follow persistence layer or resolving full pet profiles.
 */
public interface FollowQuery {

    /**
     * Ids of the pets the given pet currently follows (status FOLLOWING).
     */
    List<Long> listFollowingPetIds(Long petId);
}
