package com.fu.pets.social.presentation.dto.request;

import com.fu.pets.social.application.moderation.ReportCommand;

/**
 * REST payload for submitting a report. {@code targetType} is PET / POST / WALK; an illegal value
 * is mapped to {@code 60001} by the domain.
 */
public record SubmitReportRequest(
        String targetType,
        Long targetId,
        String reason) {

    public ReportCommand toCommand() {
        return new ReportCommand(targetType, targetId, reason);
    }
}
