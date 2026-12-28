package com.fu.pets.social.application.moderation;

/**
 * Raw input for submitting a report. {@code targetType} arrives as a string so the domain can map an
 * illegal value to {@code 60001} instead of failing at JSON deserialization.
 */
public record ReportCommand(
        String targetType,
        Long targetId,
        String reason) {
}
