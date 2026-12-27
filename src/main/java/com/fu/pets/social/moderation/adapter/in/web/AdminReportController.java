package com.fu.pets.social.moderation.adapter.in.web;

import com.fu.pets.social.moderation.application.port.in.ReportUseCase;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST adapter for the admin report-resolution flow. The admin check is enforced in the application
 * layer (role code {@code admin}), so a non-admin caller receives {@code 70001}.
 */
@RestController
@RequestMapping("/api/admin/reports")
public class AdminReportController {

    private final ReportUseCase reportUseCase;

    public AdminReportController(ReportUseCase reportUseCase) {
        this.reportUseCase = reportUseCase;
    }

    @PostMapping("/{id}/resolve")
    public ReportResponse resolve(@PathVariable Long id, @RequestBody ResolveReportRequest request) {
        return ReportResponse.from(reportUseCase.resolveReport(currentUserId(), id, request.resolution()));
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return (Long) authentication.getDetails();
    }
}
