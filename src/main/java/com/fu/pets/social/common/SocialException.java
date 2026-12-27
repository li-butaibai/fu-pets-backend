package com.fu.pets.social.common;

/**
 * A business failure in the social bounded context, carrying a stable {@link SocialErrorCode}.
 * Mapped to the unified error envelope by {@code SocialApiExceptionHandler}.
 */
public class SocialException extends RuntimeException {

    private final SocialErrorCode errorCode;

    public SocialException(SocialErrorCode errorCode) {
        super(errorCode.defaultMessage());
        this.errorCode = errorCode;
    }

    public SocialErrorCode errorCode() {
        return errorCode;
    }
}
