package com.fu.pets.social.identity.application;

/**
 * Read model for a role shown in the user-management UI (id / code / name).
 */
public record RoleView(Long id, String code, String name) {
}
