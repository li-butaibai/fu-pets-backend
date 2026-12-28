package com.fu.pets.social.infrastructure.hall;

import com.fu.pets.social.domain.hall.SubscriptionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ChannelSubscriptionJpaRepository extends JpaRepository<ChannelSubscriptionJpaEntity, Long> {

    Optional<ChannelSubscriptionJpaEntity> findByUserIdAndSpecies(Long userId, String species);

    List<ChannelSubscriptionJpaEntity> findByUserIdAndStatus(Long userId, SubscriptionStatus status);
}
