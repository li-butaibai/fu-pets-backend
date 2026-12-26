package com.fu.pets.identity.application;

import com.fu.pets.identity.domain.User;

import java.util.List;

/**
 * Result of a keyword paginated search over the user aggregate.
 */
public record UserSearchResult(List<User> users, long total) {
}
