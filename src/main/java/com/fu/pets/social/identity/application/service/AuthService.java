package com.fu.pets.social.identity.application.service;

import com.fu.pets.social.identity.application.TokenPair;
import com.fu.pets.social.identity.application.port.in.AuthUseCase;
import com.fu.pets.social.identity.application.port.in.TokenService;
import com.fu.pets.social.identity.application.port.out.RefreshTokenRepository;
import com.fu.pets.social.identity.application.port.out.UserRepository;
import com.fu.pets.social.identity.domain.InvalidRefreshTokenException;
import com.fu.pets.social.identity.domain.RefreshToken;
import com.fu.pets.social.identity.domain.User;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Login / refresh-rotation / logout flows. Access tokens are issued through {@link TokenService}
 * (JWT); refresh tokens are opaque 256-bit strings persisted as SHA-256 hashes with a 7-day TTL.
 */
@Service
public class AuthService implements AuthUseCase {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int REFRESH_TTL_DAYS = 7;

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final TokenService tokenService;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository, RefreshTokenRepository refreshTokenRepository,
                       TokenService tokenService, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.tokenService = tokenService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public TokenPair login(String username, String password) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new BadCredentialsException("Bad credentials"));
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw new BadCredentialsException("Bad credentials");
        }
        if (!user.isEnabled()) {
            throw new DisabledException("Account disabled");
        }
        return issuePair(user);
    }

    @Override
    @Transactional
    public TokenPair refresh(String refreshToken) {
        RefreshToken current = refreshTokenRepository.findByTokenHash(hash(refreshToken))
                .orElseThrow(InvalidRefreshTokenException::new);
        LocalDateTime now = LocalDateTime.now();
        if (current.getRevokedAt() != null || current.getExpiresAt().isBefore(now)) {
            throw new InvalidRefreshTokenException();
        }
        User user = userRepository.findById(current.getUserId())
                .filter(User::isEnabled)
                .orElseThrow(InvalidRefreshTokenException::new);

        current.setRevokedAt(now);
        refreshTokenRepository.save(current);

        String accessToken = tokenService.issueAccessToken(user.getId(), user.getUsername());
        String newRefresh = newOpaqueToken();
        RefreshToken rotated = new RefreshToken();
        rotated.setUserId(user.getId());
        rotated.setTokenHash(hash(newRefresh));
        rotated.setExpiresAt(now.plusDays(REFRESH_TTL_DAYS));
        rotated.setRotatedFromId(current.getId());
        rotated.setCreatedAt(now);
        refreshTokenRepository.save(rotated);

        return new TokenPair(accessToken, newRefresh);
    }

    @Override
    @Transactional
    public void logout(String refreshToken) {
        refreshTokenRepository.findByTokenHash(hash(refreshToken)).ifPresent(token -> {
            if (token.getRevokedAt() == null) {
                token.setRevokedAt(LocalDateTime.now());
                refreshTokenRepository.save(token);
            }
        });
    }

    private TokenPair issuePair(User user) {
        String accessToken = tokenService.issueAccessToken(user.getId(), user.getUsername());
        String refresh = newOpaqueToken();
        RefreshToken token = new RefreshToken();
        token.setUserId(user.getId());
        token.setTokenHash(hash(refresh));
        token.setExpiresAt(LocalDateTime.now().plusDays(REFRESH_TTL_DAYS));
        token.setCreatedAt(LocalDateTime.now());
        refreshTokenRepository.save(token);
        return new TokenPair(accessToken, refresh);
    }

    private static String newOpaqueToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
