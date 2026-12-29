package com.fu.pets.social.identity.domain;

/**
 * The requested username is already taken. Maps to {@code 40901}「用户名已被占用」.
 */
public class UsernameConflictException extends RuntimeException {

    public UsernameConflictException() {
        super("Username already taken");
    }
}
