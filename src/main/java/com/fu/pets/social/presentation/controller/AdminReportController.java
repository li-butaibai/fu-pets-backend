package com.fu.pets.social.presentation.controller;

import com.fu.pets.social.application.moderation.port.in.ReportUseCase;
import com.fu.pets.social.presentation.dto.request.ResolveReportRequest;
import com.fu.pets.social.presentation.dto.response.ReportResponse;
import com.fu.pets.social.presentation.mapper.ReportMapper;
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
        return ReportMapper.toResponse(reportUseCase.resolveReport(currentUserId(), id, request.resolution()));
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return (Long) authentication.getDetails();
    }
}
