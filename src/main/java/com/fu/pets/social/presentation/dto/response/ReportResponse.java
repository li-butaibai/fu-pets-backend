package com.fu.pets.social.presentation.dto.response;

import java.time.LocalDateTime;

/**
 * REST response for a report.
 */
public record ReportResponse(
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
