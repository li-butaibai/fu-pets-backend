package com.fu.pets.social.hall.domain;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;

import java.time.LocalDateTime;
import java.util.Locale;

/**
 * ChannelSubscription aggregate root. Account-level subscription to a species channel, independent
 * of following pets. The species is stored as the canonical {@code Species} name (one of the ten
 * species categories); subscribe / unsubscribe are idempotent and keep the row for the
 * {@code unique(user_id, species)} constraint.
 */
public class ChannelSubscription {

    private Long id;
    private Long userId;
    private String species;
    private SubscriptionStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public ChannelSubscription() {
    }

    public static ChannelSubscription create(Long userId, String species) {
        if (userId == null) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        String normalized = normalizeSpecies(species);
        if (normalized == null) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        ChannelSubscription subscription = new ChannelSubscription();
        subscription.userId = userId;
        subscription.species = normalized;
        subscription.status = SubscriptionStatus.SUBSCRIBED;
        subscription.createdAt = LocalDateTime.now();
        subscription.updatedAt = subscription.createdAt;
        return subscription;
    }

    public void subscribe() {
        this.status = SubscriptionStatus.SUBSCRIBED;
        this.updatedAt = LocalDateTime.now();
    }

    public void unsubscribe() {
        this.status = SubscriptionStatus.UNSUBSCRIBED;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isSubscribed() {
        return status == SubscriptionStatus.SUBSCRIBED;
    }

    private static String normalizeSpecies(String species) {
        if (species == null || species.isBlank()) {
            return null;
        }
        return species.trim().toUpperCase(Locale.ROOT);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getSpecies() {
        return species;
    }

    public void setSpecies(String species) {
        this.species = species;
    }

    public SubscriptionStatus getStatus() {
        return status;
    }

    public void setStatus(SubscriptionStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
