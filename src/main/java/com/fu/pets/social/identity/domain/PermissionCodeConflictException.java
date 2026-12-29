package com.fu.pets.social.identity.domain;

/**
 * The requested permission code is already taken. Maps to {@code 40903}「权限点 code 已存在」.
 */
public class PermissionCodeConflictException extends RuntimeException {

    public PermissionCodeConflictException() {
        super("Permission code already exists");
    }
}
