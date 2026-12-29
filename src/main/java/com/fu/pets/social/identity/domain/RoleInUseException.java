package com.fu.pets.social.identity.domain;

/**
 * The role is still bound to at least one user and must not be deleted.
 * Maps to {@code 40904}「该角色仍被用户使用，禁止删除」.
 */
public class RoleInUseException extends RuntimeException {

    public RoleInUseException() {
        super("Role in use");
    }
}
