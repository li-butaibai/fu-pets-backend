package com.fu.pets.social;

import com.fu.pets.social.identity.adapter.in.web.ApiExceptionHandler;
import com.fu.pets.social.identity.adapter.in.web.ApiResponse;
import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Locks the social error-code contract against the technical-design error table, and proves the
 * social exception handler emits the unified {@code {code, message, data}} envelope.
 */
class SocialErrorCodeTest {

    // T6 / AC4
    @Test
    void errorCodesMatchTechnicalDesign() {
        Map<Integer, HttpStatus> expected = Map.ofEntries(
                Map.entry(10001, HttpStatus.UNAUTHORIZED),
                Map.entry(10002, HttpStatus.FORBIDDEN),
                Map.entry(10003, HttpStatus.NOT_FOUND),
                Map.entry(10004, HttpStatus.BAD_REQUEST),
                Map.entry(20001, HttpStatus.BAD_REQUEST),
                Map.entry(20002, HttpStatus.BAD_REQUEST),
                Map.entry(20003, HttpStatus.BAD_REQUEST),
                Map.entry(20004, HttpStatus.BAD_REQUEST),
                Map.entry(20005, HttpStatus.BAD_REQUEST),
                Map.entry(20006, HttpStatus.BAD_REQUEST),
                Map.entry(20007, HttpStatus.CONFLICT),
                Map.entry(30001, HttpStatus.BAD_REQUEST),
                Map.entry(30002, HttpStatus.BAD_REQUEST),
                Map.entry(30003, HttpStatus.BAD_REQUEST),
                Map.entry(40001, HttpStatus.FORBIDDEN),
                Map.entry(50001, HttpStatus.BAD_REQUEST),
                Map.entry(50002, HttpStatus.BAD_REQUEST),
                Map.entry(50003, HttpStatus.CONFLICT),
                Map.entry(50004, HttpStatus.CONFLICT),
                Map.entry(50005, HttpStatus.CONFLICT),
                Map.entry(50006, HttpStatus.FORBIDDEN),
                Map.entry(50007, HttpStatus.FORBIDDEN),
                Map.entry(50008, HttpStatus.BAD_REQUEST),
                Map.entry(50009, HttpStatus.BAD_REQUEST),
                Map.entry(60001, HttpStatus.BAD_REQUEST),
                Map.entry(60002, HttpStatus.CONFLICT),
                Map.entry(70001, HttpStatus.FORBIDDEN)
        );
        assertThat(SocialErrorCode.values()).hasSize(27);
        for (var entry : expected.entrySet()) {
            SocialErrorCode code = SocialErrorCode.byCode(entry.getKey());
            assertThat(code).as("code %d exists", entry.getKey()).isNotNull();
            assertThat(code.httpStatus()).as("http status of %d", entry.getKey()).isEqualTo(entry.getValue());
        }
    }

    // T6 / AC4 — handler maps a SocialException to the {code, message, data} envelope
    @Test
    void handlerEmitsUnifiedEnvelope() {
        ApiExceptionHandler handler = new ApiExceptionHandler();
        ResponseEntity<ApiResponse<Void>> response =
                handler.handleSocialException(new SocialException(SocialErrorCode.IMAGE_TOO_LARGE));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().code()).isEqualTo(20003);
        assertThat(response.getBody().message()).isEqualTo("图片过大");
        assertThat(response.getBody().data()).isNull();
    }
}
