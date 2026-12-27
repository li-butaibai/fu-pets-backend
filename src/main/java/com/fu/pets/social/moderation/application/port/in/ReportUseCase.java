package com.fu.pets.social.moderation.application.port.in;

import com.fu.pets.social.moderation.application.ReportCommand;
import com.fu.pets.social.moderation.application.ReportView;

/**
 * Inbound port for the report flows: a logged-in user submits a report, an admin resolves it with
 * one of OFFLINE / BAN / IGNORE.
 */
public interface ReportUseCase {

    ReportView submitReport(Long reporterId, ReportCommand command);

    ReportView resolveReport(Long adminId, Long reportId, String resolution);
}
