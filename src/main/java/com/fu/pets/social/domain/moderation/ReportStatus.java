package com.fu.pets.social.domain.moderation;

/**
 * Lifecycle state of a report: PENDING until an admin resolves it, then RESOLVED. MVP keeps exactly
 * these two states; the 24h SLA is a target, not an automatic timeout.
 */
public enum ReportStatus {
    PENDING,
    RESOLVED
}
