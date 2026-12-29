package com.fu.pets.social.identity.domain;

/**
 * The requested user does not exist (or is not manageable). Maps to {@code 40401}「资源不存在」.
 */
public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException() {
        super("User not found");
    }
}
