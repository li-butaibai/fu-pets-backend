package com.fu.pets.social.moderation.application.port.out;

import com.fu.pets.social.moderation.domain.Report;

import java.util.Optional;

/**
 * Outbound port for the report aggregate.
 */
public interface ReportRepository {

    Report save(Report report);

    Report update(Report report);

    Optional<Report> findById(Long id);
}
