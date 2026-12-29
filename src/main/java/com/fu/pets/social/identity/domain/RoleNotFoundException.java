package com.fu.pets.social.identity.domain;

/**
 * The requested role does not exist. Maps to {@code 40401}「资源不存在」.
 */
public class RoleNotFoundException extends RuntimeException {

    public RoleNotFoundException() {
        super("Role not found");
    }
}
