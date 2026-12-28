package com.fu.pets.social.application.hall.port.out;

import com.fu.pets.social.domain.hall.ChannelSubscription;
import com.fu.pets.social.domain.hall.SubscriptionStatus;

import java.util.List;
import java.util.Optional;

/**
 * Outbound port for the channel subscription aggregate. Persists the account-level subscription and
 * answers the "is this species subscribed" and "which species are subscribed" queries.
 */
public interface ChannelSubscriptionRepository {

    ChannelSubscription save(ChannelSubscription subscription);

    Optional<ChannelSubscription> findByUserIdAndSpecies(Long userId, String species);

    List<ChannelSubscription> findByUserIdAndStatus(Long userId, SubscriptionStatus status);
}
