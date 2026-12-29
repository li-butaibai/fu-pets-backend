package com.fu.pets.social.file.domain;

/**
 * A file failed business validation (wrong type or too large). Maps to {@code 40001}.
 */
public class InvalidFileException extends RuntimeException {

    public InvalidFileException(String message) {
        super(message);
    }
}
