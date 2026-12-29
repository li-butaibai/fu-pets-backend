package com.fu.pets.social.identity.domain;

/**
 * A username is immutable after creation. Maps to {@code 40908}「用户名创建后不可修改」.
 */
public class UsernameImmutableException extends RuntimeException {

    public UsernameImmutableException() {
        super("Username is immutable");
    }
}
