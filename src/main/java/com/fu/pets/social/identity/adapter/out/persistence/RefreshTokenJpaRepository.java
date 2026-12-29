package com.fu.pets.social.identity.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface RefreshTokenJpaRepository extends JpaRepository<RefreshTokenJpaEntity, Long> {

    Optional<RefreshTokenJpaEntity> findByTokenHash(String tokenHash);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "UPDATE refresh_token SET revoked_at = :now WHERE user_id = :userId AND revoked_at IS NULL",
            nativeQuery = true)
    int revokeAllByUserId(@Param("userId") Long userId, @Param("now") LocalDateTime now);
}
