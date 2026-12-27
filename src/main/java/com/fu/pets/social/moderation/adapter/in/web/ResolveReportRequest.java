package com.fu.pets.social.moderation.adapter.in.web;

/**
 * REST payload for resolving a report. {@code resolution} is OFFLINE / BAN / IGNORE.
 */
public record ResolveReportRequest(String resolution) {
}
