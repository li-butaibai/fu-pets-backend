package com.fu.pets.social.identity.domain;

/**
 * The requested permission does not exist. Maps to {@code 40401}「资源不存在」.
 */
public class PermissionNotFoundException extends RuntimeException {

    public PermissionNotFoundException() {
        super("Permission not found");
    }
}
