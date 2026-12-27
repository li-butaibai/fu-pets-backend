package com.fu.pets.social.moderation;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import com.fu.pets.social.moderation.domain.Report;
import com.fu.pets.social.moderation.domain.ReportResolution;
import com.fu.pets.social.moderation.domain.ReportStatus;
import com.fu.pets.social.moderation.domain.ReportTargetType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/**
 * Domain invariants for the Report aggregate: target-type parsing (illegal -> 60001), required
 * fields, the pending -> resolved transition with the three resolutions, and the failure branches
 * mapped to stable social error codes.
 */
class ReportDomainTest {

    private static final long REPORTER_ID = 7L;
    private static final long TARGET_ID = 42L;

    // T3 / AC1 + AC2 — valid type builds a PENDING report with normalized fields
    @Test
    void createBuildsPendingReportWithNormalizedFields() {
        Report report = Report.create(REPORTER_ID, " pet ", TARGET_ID, "  内容违规  ");

        assertThat(report.getStatus()).isEqualTo(ReportStatus.PENDING);
        assertThat(report.getTargetType()).isEqualTo(ReportTargetType.PET);
        assertThat(report.getTargetId()).isEqualTo(TARGET_ID);
        assertThat(report.getReporterId()).isEqualTo(REPORTER_ID);
        assertThat(report.getReason()).isEqualTo("内容违规");
        assertThat(report.getResolution()).isNull();
    }

    // T3 / AC2 — illegal target type maps to 60001
    @Test
    void createRejectsIllegalTargetTypeWith60001() {
        assertErrorCode(SocialErrorCode.REPORT_TARGET_INVALID, () ->
                Report.create(REPORTER_ID, "COMMENT", TARGET_ID, "x"));
        assertErrorCode(SocialErrorCode.REPORT_TARGET_INVALID, () ->
                Report.create(REPORTER_ID, null, TARGET_ID, "x"));
        assertErrorCode(SocialErrorCode.REPORT_TARGET_INVALID, () ->
                Report.create(REPORTER_ID, "  ", TARGET_ID, "x"));
    }

    // required fields and reason length -> 10004
    @Test
    void createRejectsMissingFieldsAndOverlongReason() {
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () ->
                Report.create(null, "PET", TARGET_ID, "x"));
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () ->
                Report.create(REPORTER_ID, "PET", null, "x"));
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () ->
                Report.create(REPORTER_ID, "PET", TARGET_ID, "   "));
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () ->
                Report.create(REPORTER_ID, "PET", TARGET_ID, "r".repeat(501)));
    }

    // T9 — resolution transitions and idempotence guard
    @Test
    void resolveTransitionsPendingToResolved() {
        Report report = Report.create(REPORTER_ID, "POST", TARGET_ID, "x");
        report.resolve(ReportResolution.OFFLINE);

        assertThat(report.getStatus()).isEqualTo(ReportStatus.RESOLVED);
        assertThat(report.getResolution()).isEqualTo(ReportResolution.OFFLINE);
    }

    // T9 — resolving an already-resolved report fails rather than silently overwriting
    @Test
    void resolveRejectsAlreadyResolved() {
        Report report = Report.create(REPORTER_ID, "WALK", TARGET_ID, "x");
        report.resolve(ReportResolution.IGNORE);

        assertErrorCode(SocialErrorCode.BAD_REQUEST, () -> report.resolve(ReportResolution.BAN));
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () -> report.resolve(null));
    }

    // T9 — resolution parsing failure branches
    @Test
    void resolutionParseRejectsIllegalValues() {
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () -> ReportResolution.parse(null));
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () -> ReportResolution.parse("  "));
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () -> ReportResolution.parse("DELETE"));
    }

    private void assertErrorCode(SocialErrorCode expected, Runnable action) {
        SocialException ex = catchThrowableOfType(action::run, SocialException.class);
        assertThat(ex).as("throws SocialException").isNotNull();
        assertThat(ex.errorCode()).isEqualTo(expected);
    }
}
