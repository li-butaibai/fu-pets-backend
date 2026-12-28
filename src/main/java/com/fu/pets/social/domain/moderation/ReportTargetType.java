package com.fu.pets.social.domain.moderation;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;

import java.util.Locale;

/**
 * The three reportable target types. An unknown / blank value is an illegal report target and maps
 * to {@code 60001}, not the generic parameter error.
 */
public enum ReportTargetType {
    PET,
    POST,
    WALK;

    public static ReportTargetType parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new SocialException(SocialErrorCode.REPORT_TARGET_INVALID);
        }
        try {
            return valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new SocialException(SocialErrorCode.REPORT_TARGET_INVALID);
        }
    }
}
