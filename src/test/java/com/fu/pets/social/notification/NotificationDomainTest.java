package com.fu.pets.social.notification;

import com.fu.pets.social.common.NotificationType;
import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import com.fu.pets.social.notification.domain.Notification;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/**
 * Domain invariants for the Notification aggregate: the unread default on create, the eight shared
 * notification types, the ref-pair consistency rule, the read transition and its idempotency, plus
 * the failure branches mapped to stable social error codes.
 */
class NotificationDomainTest {

    private static final long RECIPIENT_ID = 7L;

    // T1 / AC1
    @Test
    void createProducesUnreadNotificationWithTypeRecipientRefAndTime() {
        Notification n = Notification.create(RECIPIENT_ID, NotificationType.FOLLOWED, "PET", 10L);

        assertThat(n.isRead()).isFalse();
        assertThat(n.getRecipientId()).isEqualTo(RECIPIENT_ID);
        assertThat(n.getType()).isEqualTo(NotificationType.FOLLOWED);
        assertThat(n.getRefType()).isEqualTo("PET");
        assertThat(n.getRefId()).isEqualTo(10L);
        assertThat(n.getCreatedAt()).isNotNull();
        assertThat(n.getUpdatedAt()).isNotNull();
    }

    // T2 / 技术约束 — shared enum, eight trigger types
    @Test
    void sharedEnumCarriesAllEightTriggerTypes() {
        assertThat(NotificationType.values()).containsExactly(
                NotificationType.FOLLOWED,
                NotificationType.LIKED,
                NotificationType.COMMENTED,
                NotificationType.FOLLOW_REQUEST,
                NotificationType.WALK_SIGNUP,
                NotificationType.WALK_CONFIRM,
                NotificationType.WALK_CANCEL,
                NotificationType.WALK_WITHDRAW);
        assertThat(NotificationType.class.getPackageName()).isEqualTo("com.fu.pets.social.common");
    }

    // T3 / AC1 — failure branches
    @Test
    void createRejectsMissingRecipientTypeOrInconsistentRef() {
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () ->
                Notification.create(null, NotificationType.FOLLOWED, "PET", 10L));
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () ->
                Notification.create(RECIPIENT_ID, null, "PET", 10L));
        // refId present but refType missing / blank
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () ->
                Notification.create(RECIPIENT_ID, NotificationType.FOLLOWED, null, 10L));
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () ->
                Notification.create(RECIPIENT_ID, NotificationType.FOLLOWED, "  ", 10L));
        // refType present but refId missing
        assertErrorCode(SocialErrorCode.BAD_REQUEST, () ->
                Notification.create(RECIPIENT_ID, NotificationType.FOLLOWED, "PET", null));
    }

    // T3 — ref pair may be absent together, and refType is trimmed
    @Test
    void createAllowsAbsentRefAndTrimsRefType() {
        Notification withoutRef = Notification.create(RECIPIENT_ID, NotificationType.LIKED, null, null);
        assertThat(withoutRef.getRefType()).isNull();
        assertThat(withoutRef.getRefId()).isNull();

        Notification trimmed = Notification.create(RECIPIENT_ID, NotificationType.LIKED, " post ", 20L);
        assertThat(trimmed.getRefType()).isEqualTo("post");
    }

    // T4 / AC3
    @Test
    void markReadTransitionsUnreadToReadAndIsIdempotent() {
        Notification n = Notification.create(RECIPIENT_ID, NotificationType.COMMENTED, "POST", 30L);
        assertThat(n.isRead()).isFalse();

        n.markRead();
        assertThat(n.isRead()).isTrue();

        n.markRead();
        assertThat(n.isRead()).isTrue();
    }

    private void assertErrorCode(SocialErrorCode expected, Runnable action) {
        SocialException ex = catchThrowableOfType(action::run, SocialException.class);
        assertThat(ex).as("throws SocialException").isNotNull();
        assertThat(ex.errorCode()).isEqualTo(expected);
    }
}
