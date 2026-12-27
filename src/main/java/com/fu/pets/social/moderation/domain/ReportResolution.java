package com.fu.pets.social.moderation.domain;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;

import java.util.Locale;

/**
 * The admin resolution for a report: take the target OFFLINE, BAN the target owner's account, or
 * IGNORE the report. An unknown value is a parameter error.
 */
public enum ReportResolution {
    OFFLINE,
    BAN,
    IGNORE;

    public static ReportResolution parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        try {
            return valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
    }
}
