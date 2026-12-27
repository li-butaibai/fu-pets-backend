package com.fu.pets.social.hall.adapter.out.persistence;

import com.fu.pets.social.hall.application.port.out.ChannelSubscriptionRepository;
import com.fu.pets.social.hall.domain.ChannelSubscription;
import com.fu.pets.social.hall.domain.SubscriptionStatus;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Outbound adapter: adapts the channel subscription aggregate port to Spring Data JPA.
 */
@Component
public class ChannelSubscriptionPersistenceAdapter implements ChannelSubscriptionRepository {

    private final ChannelSubscriptionJpaRepository jpaRepository;

    public ChannelSubscriptionPersistenceAdapter(ChannelSubscriptionJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public ChannelSubscription save(ChannelSubscription subscription) {
        ChannelSubscriptionJpaEntity saved = jpaRepository.save(toEntity(subscription));
        subscription.setId(saved.getId());
        return subscription;
    }

    @Override
    public Optional<ChannelSubscription> findByUserIdAndSpecies(Long userId, String species) {
        return jpaRepository.findByUserIdAndSpecies(userId, species).map(this::toDomain);
    }

    @Override
    public List<ChannelSubscription> findByUserIdAndStatus(Long userId, SubscriptionStatus status) {
        return jpaRepository.findByUserIdAndStatus(userId, status).stream().map(this::toDomain).toList();
    }

    private ChannelSubscription toDomain(ChannelSubscriptionJpaEntity entity) {
        ChannelSubscription subscription = new ChannelSubscription();
        subscription.setId(entity.getId());
        subscription.setUserId(entity.getUserId());
        subscription.setSpecies(entity.getSpecies());
        subscription.setStatus(entity.getStatus());
        subscription.setCreatedAt(entity.getCreatedAt());
        subscription.setUpdatedAt(entity.getUpdatedAt());
        return subscription;
    }

    private ChannelSubscriptionJpaEntity toEntity(ChannelSubscription subscription) {
        ChannelSubscriptionJpaEntity entity = new ChannelSubscriptionJpaEntity();
        entity.setId(subscription.getId());
        entity.setUserId(subscription.getUserId());
        entity.setSpecies(subscription.getSpecies());
        entity.setStatus(subscription.getStatus());
        entity.setCreatedAt(subscription.getCreatedAt());
        entity.setUpdatedAt(subscription.getUpdatedAt());
        return entity;
    }
}
