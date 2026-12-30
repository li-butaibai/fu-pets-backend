package com.fu.pets.social.identity;

import com.fu.pets.social.identity.adapter.in.web.ApiExceptionHandler;
import com.fu.pets.social.identity.adapter.in.web.ApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit coverage for the shared {@link ApiExceptionHandler} web-layer mappings that cannot be
 * exercised through MockMvc (the servlet-container multipart size limit is not enforced there).
 */
class ApiExceptionHandlerTest {

    private final ApiExceptionHandler handler = new ApiExceptionHandler();

    @Test
    void maxUploadSizeOnSocialEndpointMapsToImageTooLarge() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/social/files");

        ResponseEntity<ApiResponse<Void>> response =
                handler.handleMaxUploadSize(new MaxUploadSizeExceededException(10 * 1024 * 1024), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().code()).isEqualTo(20003);
    }

    @Test
    void maxUploadSizeOnIdentityEndpointKeepsValidationFailed() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/files");

        ResponseEntity<ApiResponse<Void>> response =
                handler.handleMaxUploadSize(new MaxUploadSizeExceededException(10 * 1024 * 1024), request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().code()).isEqualTo(40001);
    }
}
