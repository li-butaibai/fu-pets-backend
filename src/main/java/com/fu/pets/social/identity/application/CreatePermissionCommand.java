package com.fu.pets.social.identity.application;

/**
 * Command to create a permission point from a code (lowercase {@code resource:action}) and a name.
 */
public record CreatePermissionCommand(String code, String name) {
}
