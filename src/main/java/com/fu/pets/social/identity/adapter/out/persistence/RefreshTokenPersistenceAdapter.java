package com.fu.pets.social.identity.adapter.out.persistence;

import com.fu.pets.social.identity.application.port.out.RefreshTokenRepository;
import com.fu.pets.social.identity.domain.RefreshToken;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Outbound adapter for refresh tokens: adapts the refresh-token port to Spring Data JPA.
 */
@Component
public class RefreshTokenPersistenceAdapter implements RefreshTokenRepository {

    private final RefreshTokenJpaRepository refreshTokenJpaRepository;

    public RefreshTokenPersistenceAdapter(RefreshTokenJpaRepository refreshTokenJpaRepository) {
        this.refreshTokenJpaRepository = refreshTokenJpaRepository;
    }

    @Override
    public Optional<RefreshToken> findByTokenHash(String tokenHash) {
        return refreshTokenJpaRepository.findByTokenHash(tokenHash).map(this::toDomain);
    }

    @Override
    public RefreshToken save(RefreshToken token) {
        return toDomain(refreshTokenJpaRepository.save(toEntity(token)));
    }

    @Override
    public void revokeAllByUserId(Long userId) {
        refreshTokenJpaRepository.revokeAllByUserId(userId, LocalDateTime.now());
    }

    private RefreshToken toDomain(RefreshTokenJpaEntity entity) {
        RefreshToken token = new RefreshToken();
        token.setId(entity.getId());
        token.setUserId(entity.getUserId());
        token.setTokenHash(entity.getTokenHash());
        token.setExpiresAt(entity.getExpiresAt());
        token.setRevokedAt(entity.getRevokedAt());
        token.setRotatedFromId(entity.getRotatedFromId());
        token.setCreatedAt(entity.getCreatedAt());
        return token;
    }

    private RefreshTokenJpaEntity toEntity(RefreshToken token) {
        RefreshTokenJpaEntity entity = new RefreshTokenJpaEntity();
        entity.setId(token.getId());
        entity.setUserId(token.getUserId());
        entity.setTokenHash(token.getTokenHash());
        entity.setExpiresAt(token.getExpiresAt());
        entity.setRevokedAt(token.getRevokedAt());
        entity.setRotatedFromId(token.getRotatedFromId());
        entity.setCreatedAt(token.getCreatedAt());
        return entity;
    }
}
