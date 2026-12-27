package com.fu.pets.social.moderation.adapter.in.web;

import com.fu.pets.social.moderation.application.ReportView;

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

    public static ReportResponse from(ReportView view) {
        return new ReportResponse(
                view.id(),
                view.targetType(),
                view.targetId(),
                view.reporterId(),
                view.reason(),
                view.status(),
                view.resolution(),
                view.createdAt(),
                view.updatedAt());
    }
}
