package com.fu.pets.social.domain.moderation;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;

import java.time.LocalDateTime;

/**
 * Report aggregate root. A logged-in user reports a pet / post / walk target with a reason; the
 * report starts PENDING and an admin resolves it exactly once (OFFLINE / BAN / IGNORE). The target
 * identity is a {@code target_type + target_id} pair without a foreign key, so the target is
 * validated through the subdomain ports at resolve time.
 */
public class Report {

    private static final int REASON_MAX = 500;

    private Long id;
    private ReportTargetType targetType;
    private Long targetId;
    private Long reporterId;
    private String reason;
    private ReportStatus status = ReportStatus.PENDING;
    private ReportResolution resolution;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Report() {
    }

    public static Report create(Long reporterId, String targetTypeRaw, Long targetId, String reason) {
        if (reporterId == null || targetId == null) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        Report report = new Report();
        report.reporterId = reporterId;
        report.targetType = ReportTargetType.parse(targetTypeRaw);
        report.targetId = targetId;
        report.reason = validateReason(reason);
        report.status = ReportStatus.PENDING;
        report.resolution = null;
        report.createdAt = LocalDateTime.now();
        report.updatedAt = report.createdAt;
        return report;
    }

    public void resolve(ReportResolution resolution) {
        if (resolution == null) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        if (status != ReportStatus.PENDING) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        this.resolution = resolution;
        this.status = ReportStatus.RESOLVED;
        this.updatedAt = LocalDateTime.now();
    }

    private static String validateReason(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        String reason = raw.trim();
        if (reason.length() > REASON_MAX) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        return reason;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public ReportTargetType getTargetType() {
        return targetType;
    }

    public void setTargetType(ReportTargetType targetType) {
        this.targetType = targetType;
    }

    public Long getTargetId() {
        return targetId;
    }

    public void setTargetId(Long targetId) {
        this.targetId = targetId;
    }

    public Long getReporterId() {
        return reporterId;
    }

    public void setReporterId(Long reporterId) {
        this.reporterId = reporterId;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }

    public ReportStatus getStatus() {
        return status;
    }

    public void setStatus(ReportStatus status) {
        this.status = status;
    }

    public ReportResolution getResolution() {
        return resolution;
    }

    public void setResolution(ReportResolution resolution) {
        this.resolution = resolution;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
