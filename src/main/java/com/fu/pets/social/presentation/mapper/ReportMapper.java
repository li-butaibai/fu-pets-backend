package com.fu.pets.social.presentation.mapper;

import com.fu.pets.social.application.moderation.ReportView;
import com.fu.pets.social.presentation.dto.response.ReportResponse;

/**
 * Maps the report read model to its REST response DTO. Stateless utility.
 */
public final class ReportMapper {

    private ReportMapper() {
    }

    public static ReportResponse toResponse(ReportView view) {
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
