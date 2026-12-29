package com.fu.pets.social.identity.domain;

/**
 * The requested phone number is already taken. Maps to {@code 40910}「手机号已被占用」.
 */
public class PhoneConflictException extends RuntimeException {

    public PhoneConflictException() {
        super("Phone already taken");
    }
}
