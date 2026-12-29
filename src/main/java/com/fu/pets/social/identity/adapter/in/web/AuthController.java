package com.fu.pets.social.identity.adapter.in.web;

import com.fu.pets.social.identity.application.RegisterCommand;
import com.fu.pets.social.identity.application.TokenPair;
import com.fu.pets.social.identity.application.UserProfile;
import com.fu.pets.social.identity.application.port.in.AuthUseCase;
import com.fu.pets.social.identity.application.port.in.RegisterUseCase;
import com.fu.pets.social.identity.application.port.in.UserProfileQuery;
import com.fu.pets.social.identity.domain.UnauthorizedException;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST adapter for the authentication endpoints. Login / refresh / register are public; profile /
 * logout require a valid access token (enforced by the security filter chain).
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthUseCase authUseCase;
    private final RegisterUseCase registerUseCase;
    private final UserProfileQuery userProfileQuery;

    public AuthController(AuthUseCase authUseCase, RegisterUseCase registerUseCase,
                          UserProfileQuery userProfileQuery) {
        this.authUseCase = authUseCase;
        this.registerUseCase = registerUseCase;
        this.userProfileQuery = userProfileQuery;
    }

    @PostMapping("/login")
    public TokenPair login(@Valid @RequestBody LoginRequest request) {
        return authUseCase.login(request.username(), request.password());
    }

    @PostMapping("/register")
    public ApiResponse<Void> register(@Valid @RequestBody RegisterRequest request) {
        registerUseCase.register(new RegisterCommand(
                request.username(),
                request.password(),
                request.nickname(),
                request.avatar(),
                request.phone(),
                request.email(),
                request.provinceCode(),
                request.cityCode(),
                request.districtCode()
        ));
        return ApiResponse.ok(null);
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
