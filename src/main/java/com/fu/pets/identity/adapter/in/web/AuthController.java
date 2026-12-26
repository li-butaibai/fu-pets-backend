package com.fu.pets.identity.adapter.in.web;

import com.fu.pets.identity.application.TokenPair;
import com.fu.pets.identity.application.UserProfile;
import com.fu.pets.identity.application.port.in.AuthUseCase;
import com.fu.pets.identity.application.port.in.UserProfileQuery;
import com.fu.pets.identity.domain.UnauthorizedException;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST adapter for the authentication endpoints. Login / refresh are public; profile / logout
 * require a valid access token (enforced by the security filter chain).
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthUseCase authUseCase;
    private final UserProfileQuery userProfileQuery;

    public AuthController(AuthUseCase authUseCase, UserProfileQuery userProfileQuery) {
        this.authUseCase = authUseCase;
        this.userProfileQuery = userProfileQuery;
    }

    @PostMapping("/login")
    public TokenPair login(@Valid @RequestBody LoginRequest request) {
        return authUseCase.login(request.username(), request.password());
    }

    @PostMapping("/refresh")
    public TokenPair refresh(@Valid @RequestBody RefreshRequest request) {
        return authUseCase.refresh(request.refreshToken());
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@Valid @RequestBody RefreshRequest request) {
        authUseCase.logout(request.refreshToken());
        return ApiResponse.ok(null);
    }

    @GetMapping("/profile")
    public UserProfile profile() {
        Long userId = currentUserId();
        return userProfileQuery.loadProfile(userId).orElseThrow(UnauthorizedException::new);
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return (Long) authentication.getDetails();
    }
}
