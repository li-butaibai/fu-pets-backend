package com.fu.pets.social.application.moderation;

import java.time.LocalDateTime;

/**
 * Read model for a report. {@code resolution} is {@code null} until the report is resolved.
 */
public record ReportView(
        Long id,
        String targetType,
        Long targetId,
        Long reporterId,
        String reason,
        String status,
        String resolution,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
