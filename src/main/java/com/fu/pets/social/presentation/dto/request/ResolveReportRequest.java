package com.fu.pets.social.presentation.dto.request;

/**
 * REST payload for resolving a report. {@code resolution} is OFFLINE / BAN / IGNORE.
 */
public record ResolveReportRequest(String resolution) {
}
