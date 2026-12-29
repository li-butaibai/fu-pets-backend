package com.fu.pets.social.identity.domain;

/**
 * The requested email is already taken. Maps to {@code 40909}「邮箱已被占用」.
 */
public class EmailConflictException extends RuntimeException {

    public EmailConflictException() {
        super("Email already taken");
    }
}
