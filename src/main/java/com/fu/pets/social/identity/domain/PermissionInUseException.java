package com.fu.pets.social.identity.domain;

/**
 * The permission point is still referenced by a role and must not be deleted.
 * Maps to {@code 40905}「该权限点仍被角色引用，禁止删除」.
 */
public class PermissionInUseException extends RuntimeException {

    public PermissionInUseException() {
        super("Permission in use");
    }
}
