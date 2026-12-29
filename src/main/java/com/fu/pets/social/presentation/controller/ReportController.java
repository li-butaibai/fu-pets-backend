package com.fu.pets.social.presentation.controller;

import com.fu.pets.social.application.moderation.port.in.ReportUseCase;
import com.fu.pets.social.presentation.dto.request.SubmitReportRequest;
import com.fu.pets.social.presentation.dto.response.ReportResponse;
import com.fu.pets.social.presentation.mapper.ReportMapper;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST adapter for submitting a report. Requires a valid access token; the reporter is the current
 * account.
 */
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportUseCase reportUseCase;

    public ReportController(ReportUseCase reportUseCase) {
        this.reportUseCase = reportUseCase;
    }

    @PostMapping
    public ReportResponse submit(@RequestBody SubmitReportRequest request) {
        return ReportMapper.toResponse(reportUseCase.submitReport(currentUserId(), request.toCommand()));
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return (Long) authentication.getDetails();
    }
}
