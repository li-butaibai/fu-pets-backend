package com.fu.pets.social.application.moderation.port.in;

import com.fu.pets.social.application.moderation.ReportCommand;
import com.fu.pets.social.application.moderation.ReportView;

/**
 * Inbound port for the report flows: a logged-in user submits a report, an admin resolves it with
 * one of OFFLINE / BAN / IGNORE.
 */
public interface ReportUseCase {

    ReportView submitReport(Long reporterId, ReportCommand command);

    ReportView resolveReport(Long adminId, Long reportId, String resolution);
}
