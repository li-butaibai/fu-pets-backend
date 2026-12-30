package com.fu.pets.social.identity.adapter.in.web;

import com.fu.pets.social.file.domain.InvalidFileException;
import com.fu.pets.social.identity.domain.EmailConflictException;
import com.fu.pets.social.identity.domain.InvalidRefreshTokenException;
import com.fu.pets.social.identity.domain.PermissionCodeConflictException;
import com.fu.pets.social.identity.domain.PermissionInUseException;
import com.fu.pets.social.identity.domain.PermissionNotFoundException;
import com.fu.pets.social.identity.domain.PresetRoleProtectedException;
import com.fu.pets.social.identity.domain.PhoneConflictException;
import com.fu.pets.social.identity.domain.ProtectedAdminException;
import com.fu.pets.social.identity.domain.RegistrationValidationException;
import com.fu.pets.social.identity.domain.RoleCodeConflictException;
import com.fu.pets.social.identity.domain.RoleInUseException;
import com.fu.pets.social.identity.domain.RoleNotFoundException;
import com.fu.pets.social.identity.domain.UnauthorizedException;
import com.fu.pets.social.identity.domain.UserNotFoundException;
import com.fu.pets.social.identity.domain.UsernameConflictException;
import com.fu.pets.social.identity.domain.UsernameImmutableException;
import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/**
 * Maps exceptions to the unified error envelope and the correct HTTP status.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidation(MethodArgumentNotValidException ex) {
        String detail = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .reduce((a, b) -> a + "; " + b)
                .orElse(ApiErrorCode.VALIDATION_FAILED.defaultMessage());
        return build(ApiErrorCode.VALIDATION_FAILED, detail);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiResponse<Void>> handleBadCredentials(BadCredentialsException ex) {
        return build(ApiErrorCode.BAD_CREDENTIALS, ApiErrorCode.BAD_CREDENTIALS.defaultMessage());
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ApiResponse<Void>> handleDisabled(DisabledException ex) {
        return build(ApiErrorCode.ACCOUNT_DISABLED, ApiErrorCode.ACCOUNT_DISABLED.defaultMessage());
    }

    @ExceptionHandler(InvalidRefreshTokenException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidRefreshToken(InvalidRefreshTokenException ex) {
        return build(ApiErrorCode.INVALID_REFRESH_TOKEN, ApiErrorCode.INVALID_REFRESH_TOKEN.defaultMessage());
    }

    @ExceptionHandler(UsernameConflictException.class)
    public ResponseEntity<ApiResponse<Void>> handleUsernameConflict(UsernameConflictException ex) {
        return build(ApiErrorCode.USERNAME_CONFLICT, ApiErrorCode.USERNAME_CONFLICT.defaultMessage());
    }

    @ExceptionHandler(ProtectedAdminException.class)
    public ResponseEntity<ApiResponse<Void>> handleProtectedAdmin(ProtectedAdminException ex) {
        return build(ApiErrorCode.PROTECTED_ADMIN, ApiErrorCode.PROTECTED_ADMIN.defaultMessage());
    }

    @ExceptionHandler(UsernameImmutableException.class)
    public ResponseEntity<ApiResponse<Void>> handleUsernameImmutable(UsernameImmutableException ex) {
        return build(ApiErrorCode.USERNAME_IMMUTABLE, ApiErrorCode.USERNAME_IMMUTABLE.defaultMessage());
    }

    @ExceptionHandler(EmailConflictException.class)
    public ResponseEntity<ApiResponse<Void>> handleEmailConflict(EmailConflictException ex) {
        return build(ApiErrorCode.EMAIL_CONFLICT, ApiErrorCode.EMAIL_CONFLICT.defaultMessage());
    }

    @ExceptionHandler(PhoneConflictException.class)
    public ResponseEntity<ApiResponse<Void>> handlePhoneConflict(PhoneConflictException ex) {
        return build(ApiErrorCode.PHONE_CONFLICT, ApiErrorCode.PHONE_CONFLICT.defaultMessage());
    }

    @ExceptionHandler(InvalidFileException.class)
    public ResponseEntity<ApiResponse<Void>> handleInvalidFile(InvalidFileException ex) {
        return build(ApiErrorCode.VALIDATION_FAILED, ex.getMessage());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse<Void>> handleMaxUploadSize(MaxUploadSizeExceededException ex,
                                                                 HttpServletRequest request) {
        if (request != null && request.getRequestURI().startsWith("/api/social/files")) {
            return ResponseEntity.status(SocialErrorCode.IMAGE_TOO_LARGE.httpStatus())
                    .body(ApiResponse.error(SocialErrorCode.IMAGE_TOO_LARGE.code(),
                            SocialErrorCode.IMAGE_TOO_LARGE.defaultMessage()));
        }
        return build(ApiErrorCode.VALIDATION_FAILED, "图片大小不能超过 2MB");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingParam(MissingServletRequestParameterException ex) {
        return build(SocialErrorCode.BAD_REQUEST,
                "缺少必填参数 " + ex.getParameterName());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnreadable(HttpMessageNotReadableException ex) {
        return build(SocialErrorCode.BAD_REQUEST, SocialErrorCode.BAD_REQUEST.defaultMessage());
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleUserNotFound(UserNotFoundException ex) {
        return build(ApiErrorCode.NOT_FOUND, ApiErrorCode.NOT_FOUND.defaultMessage());
    }

    @ExceptionHandler(PermissionCodeConflictException.class)
    public ResponseEntity<ApiResponse<Void>> handlePermissionCodeConflict(PermissionCodeConflictException ex) {
        return build(ApiErrorCode.PERMISSION_CODE_CONFLICT, ApiErrorCode.PERMISSION_CODE_CONFLICT.defaultMessage());
    }

    @ExceptionHandler(PermissionInUseException.class)
    public ResponseEntity<ApiResponse<Void>> handlePermissionInUse(PermissionInUseException ex) {
        return build(ApiErrorCode.PERMISSION_IN_USE, ApiErrorCode.PERMISSION_IN_USE.defaultMessage());
    }

    @ExceptionHandler(PermissionNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handlePermissionNotFound(PermissionNotFoundException ex) {
        return build(ApiErrorCode.NOT_FOUND, ApiErrorCode.NOT_FOUND.defaultMessage());
    }

    @ExceptionHandler(RoleCodeConflictException.class)
    public ResponseEntity<ApiResponse<Void>> handleRoleCodeConflict(RoleCodeConflictException ex) {
        return build(ApiErrorCode.ROLE_CODE_CONFLICT, ApiErrorCode.ROLE_CODE_CONFLICT.defaultMessage());
    }

    @ExceptionHandler(RoleInUseException.class)
    public ResponseEntity<ApiResponse<Void>> handleRoleInUse(RoleInUseException ex) {
        return build(ApiErrorCode.ROLE_IN_USE, ApiErrorCode.ROLE_IN_USE.defaultMessage());
    }

    @ExceptionHandler(PresetRoleProtectedException.class)
    public ResponseEntity<ApiResponse<Void>> handlePresetRoleProtected(PresetRoleProtectedException ex) {
        return build(ApiErrorCode.PRESET_ROLE_PROTECTED, ApiErrorCode.PRESET_ROLE_PROTECTED.defaultMessage());
    }

    @ExceptionHandler(RoleNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleRoleNotFound(RoleNotFoundException ex) {
        return build(ApiErrorCode.NOT_FOUND, ApiErrorCode.NOT_FOUND.defaultMessage());
    }

    @ExceptionHandler(RegistrationValidationException.class)
    public ResponseEntity<ApiResponse<Void>> handleRegistrationValidation(RegistrationValidationException ex) {
        return build(ApiErrorCode.VALIDATION_FAILED, ex.getMessage());
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ApiResponse<Void>> handleUnauthorized(UnauthorizedException ex) {
        return build(ApiErrorCode.UNAUTHORIZED, ApiErrorCode.UNAUTHORIZED.defaultMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(AccessDeniedException ex) {
        return build(ApiErrorCode.ACCESS_DENIED, ApiErrorCode.ACCESS_DENIED.defaultMessage());
    }

    @ExceptionHandler(SocialException.class)
    public ResponseEntity<ApiResponse<Void>> handleSocialException(SocialException ex) {
        SocialErrorCode error = ex.errorCode();
        return ResponseEntity.status(error.httpStatus())
                .body(ApiResponse.error(error.code(), error.defaultMessage()));
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ApiResponse<Void>> handleSystem(RuntimeException ex) {
        log.error("Unhandled exception", ex);
        return build(ApiErrorCode.SYSTEM_ERROR, ApiErrorCode.SYSTEM_ERROR.defaultMessage());
    }

    private ResponseEntity<ApiResponse<Void>> build(ApiErrorCode error, String message) {
        return ResponseEntity.status(error.httpStatus()).body(ApiResponse.error(error.code(), message));
    }

    private ResponseEntity<ApiResponse<Void>> build(SocialErrorCode error, String message) {
        return ResponseEntity.status(error.httpStatus()).body(ApiResponse.error(error.code(), message));
    }
}
