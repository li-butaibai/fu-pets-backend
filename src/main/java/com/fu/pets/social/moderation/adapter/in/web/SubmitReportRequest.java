package com.fu.pets.social.moderation.adapter.in.web;

import com.fu.pets.social.moderation.application.ReportCommand;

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
