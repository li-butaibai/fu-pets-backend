package com.fu.pets.social.hall;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import com.fu.pets.social.hall.domain.ChannelSubscription;
import com.fu.pets.social.hall.domain.SubscriptionStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/**
 * Domain invariants for the ChannelSubscription aggregate: creation validation (null user / blank
 * species), the account-level SUBSCRIBED / UNSUBSCRIBED lifecycle, and the idempotent subscribe /
 * unsubscribe transitions mapped to stable social error codes.
 */
class ChannelSubscriptionDomainTest {

    private static final long USER = 1L;

    // T1 / AC4 — creation invariants
    @Test
    void createValidatesUserAndSpecies() {
        assertError(SocialErrorCode.BAD_REQUEST, () -> ChannelSubscription.create(null, "DOG"));
        assertError(SocialErrorCode.BAD_REQUEST, () -> ChannelSubscription.create(USER, null));
        assertError(SocialErrorCode.BAD_REQUEST, () -> ChannelSubscription.create(USER, "   "));

        ChannelSubscription subscription = ChannelSubscription.create(USER, "CAT");
        assertThat(subscription.getUserId()).isEqualTo(USER);
        assertThat(subscription.getSpecies()).isEqualTo("CAT");
        assertThat(subscription.getStatus()).isEqualTo(SubscriptionStatus.SUBSCRIBED);
        assertThat(subscription.isSubscribed()).isTrue();
    }

    // T1 / AC4 — subscribe / unsubscribe are idempotent, unsubscribe then re-subscribe reactivates
    @Test
    void subscribeAndUnsubscribeAreIdempotent() {
        ChannelSubscription subscription = ChannelSubscription.create(USER, "CAT");

        subscription.subscribe();
        assertThat(subscription.isSubscribed()).isTrue();

        subscription.unsubscribe();
        assertThat(subscription.isSubscribed()).isFalse();

        subscription.unsubscribe();
        assertThat(subscription.isSubscribed()).isFalse();

        subscription.subscribe();
        assertThat(subscription.isSubscribed()).isTrue();
    }

    private void assertError(SocialErrorCode expected, Runnable action) {
        SocialException ex = catchThrowableOfType(action::run, SocialException.class);
        assertThat(ex).as("throws SocialException").isNotNull();
        assertThat(ex.errorCode()).isEqualTo(expected);
    }
}
