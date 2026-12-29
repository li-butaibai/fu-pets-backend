package com.fu.pets.social.identity.domain;

/**
 * The requested role code is already taken. Maps to {@code 40902}「角色 code 已存在」.
 */
public class RoleCodeConflictException extends RuntimeException {

    public RoleCodeConflictException() {
        super("Role code already exists");
    }
}
