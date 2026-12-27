package com.fu.pets.social.hall.domain;

/**
 * Lifecycle state of a channel subscription. SUBSCRIBED keeps the species channel in the user's
 * channel list; UNSUBSCRIBED is the soft-cancelled state (the row is kept for the
 * {@code unique(user_id, species)} constraint and re-activation).
 */
public enum SubscriptionStatus {
    SUBSCRIBED,
    UNSUBSCRIBED
}
