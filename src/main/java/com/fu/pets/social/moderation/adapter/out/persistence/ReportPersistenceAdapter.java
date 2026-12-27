package com.fu.pets.social.moderation.adapter.out.persistence;

import com.fu.pets.social.moderation.application.port.out.ReportRepository;
import com.fu.pets.social.moderation.domain.Report;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Outbound adapter: adapts the report aggregate port to Spring Data JPA.
 */
@Component
public class ReportPersistenceAdapter implements ReportRepository {

    private final ReportJpaRepository reportJpaRepository;

    public ReportPersistenceAdapter(ReportJpaRepository reportJpaRepository) {
        this.reportJpaRepository = reportJpaRepository;
    }

    @Override
    public Report save(Report report) {
        ReportJpaEntity saved = reportJpaRepository.save(toEntity(report));
        report.setId(saved.getId());
        return report;
    }

    @Override
    public Report update(Report report) {
        return toDomain(reportJpaRepository.save(toEntity(report)));
    }

    @Override
    public Optional<Report> findById(Long id) {
        return reportJpaRepository.findById(id).map(this::toDomain);
    }

    private Report toDomain(ReportJpaEntity entity) {
        Report report = new Report();
        report.setId(entity.getId());
        report.setTargetType(entity.getTargetType());
        report.setTargetId(entity.getTargetId());
        report.setReporterId(entity.getReporterId());
        report.setReason(entity.getReason());
        report.setStatus(entity.getStatus());
        report.setResolution(entity.getResolution());
        report.setCreatedAt(entity.getCreatedAt());
        report.setUpdatedAt(entity.getUpdatedAt());
        return report;
    }

    private ReportJpaEntity toEntity(Report report) {
        ReportJpaEntity entity = new ReportJpaEntity();
        entity.setId(report.getId());
        entity.setTargetType(report.getTargetType());
        entity.setTargetId(report.getTargetId());
        entity.setReporterId(report.getReporterId());
        entity.setReason(report.getReason());
        entity.setStatus(report.getStatus());
        entity.setResolution(report.getResolution());
        entity.setCreatedAt(report.getCreatedAt());
        entity.setUpdatedAt(report.getUpdatedAt());
        return entity;
    }
}
