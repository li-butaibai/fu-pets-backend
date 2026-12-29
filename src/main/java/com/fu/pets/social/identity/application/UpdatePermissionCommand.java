package com.fu.pets.social.identity.application;

/**
 * Command to update a permission point. Only the name is editable; the code is immutable after
 * creation, so it is not part of this command.
 */
public record UpdatePermissionCommand(String name) {
}
