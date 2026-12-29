package com.fu.pets.social.identity.application;

import java.util.Set;

/**
 * Command to create a role from a lowercase code, a display name and an optional set of
 * permission ids. Code uniqueness and permission existence are checked by the application service.
 */
public record CreateRoleCommand(String code, String name, Set<Long> permissionIds) {
}
