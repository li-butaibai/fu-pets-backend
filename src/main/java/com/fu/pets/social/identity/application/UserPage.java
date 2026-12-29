package com.fu.pets.social.identity.application;

import java.util.List;

/**
 * Paged read model for the user-management list.
 */
public record UserPage(List<UserView> items, long total, int page, int pageSize) {
}
