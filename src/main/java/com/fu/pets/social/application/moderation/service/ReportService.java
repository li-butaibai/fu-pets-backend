package com.fu.pets.social.application.moderation.service;

import com.fu.pets.social.identity.application.port.in.UserManageUseCase;
import com.fu.pets.social.identity.application.port.out.UserRepository;
import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import com.fu.pets.social.application.moderation.ReportCommand;
import com.fu.pets.social.application.moderation.ReportView;
import com.fu.pets.social.application.moderation.port.in.ReportUseCase;
import com.fu.pets.social.application.moderation.port.out.ReportRepository;
import com.fu.pets.social.application.moderation.port.out.ReportedTargetPort;
import com.fu.pets.social.domain.moderation.Report;
import com.fu.pets.social.domain.moderation.ReportResolution;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Report flows: a logged-in user submits a report (PENDING), an admin resolves it as OFFLINE (take
 * the target down via the reported-target port), BAN (disable the target owner's account via
 * identity) or IGNORE. The admin check reuses identity RBAC (role code {@code admin}).
 */
@Service
public class ReportService implements ReportUseCase {

    private static final String ADMIN_ROLE_CODE = "admin";

    private final ReportRepository reportRepository;
    private final ReportedTargetPort reportedTargetPort;
    private final UserManageUseCase userManageUseCase;
    private final UserRepository userRepository;

    public ReportService(ReportRepository reportRepository,
                         ReportedTargetPort reportedTargetPort,
                         UserManageUseCase userManageUseCase,
                         UserRepository userRepository) {
        this.reportRepository = reportRepository;
        this.reportedTargetPort = reportedTargetPort;
        this.userManageUseCase = userManageUseCase;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public ReportView submitReport(Long reporterId, ReportCommand command) {
        Report report = Report.create(reporterId, command.targetType(), command.targetId(), command.reason());
        return toView(reportRepository.save(report));
    }

    @Override
    @Transactional
    public ReportView resolveReport(Long adminId, Long reportId, String resolutionRaw) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
        requireAdmin(adminId);
        ReportResolution resolution = ReportResolution.parse(resolutionRaw);
        report.resolve(resolution);
        applyResolution(report, resolution);
        return toView(reportRepository.update(report));
    }

    private void applyResolution(Report report, ReportResolution resolution) {
        switch (resolution) {
            case OFFLINE -> reportedTargetPort.takeOffline(report.getTargetType(), report.getTargetId());
            case BAN -> {
                Long ownerId = reportedTargetPort.findOwnerAccountId(report.getTargetType(), report.getTargetId())
                        .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
                userManageUseCase.disableUser(ownerId);
            }
            case IGNORE -> {
                // no change to the reported target
            }
        }
    }

    private void requireAdmin(Long adminId) {
        if (adminId == null || !userRepository.findRoleCodesByUserId(adminId).contains(ADMIN_ROLE_CODE)) {
            throw new SocialException(SocialErrorCode.ADMIN_ONLY);
        }
    }

    private ReportView toView(Report report) {
        return new ReportView(
                report.getId(),
                report.getTargetType().name(),
                report.getTargetId(),
                report.getReporterId(),
                report.getReason(),
                report.getStatus().name(),
                report.getResolution() == null ? null : report.getResolution().name(),
                report.getCreatedAt(),
                report.getUpdatedAt());
    }
}
