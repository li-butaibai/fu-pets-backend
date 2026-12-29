package com.fu.pets.social.identity.application;

import java.util.Set;

/**
 * Command to update a role. Only the name and permission set are editable; the code is immutable
 * after creation, so it is not part of this command.
 */
public record UpdateRoleCommand(String name, Set<Long> permissionIds) {
}
