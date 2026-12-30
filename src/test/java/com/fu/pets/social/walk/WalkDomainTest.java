package com.fu.pets.social.walk;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import com.fu.pets.social.domain.walk.WalkInvitation;
import com.fu.pets.social.domain.walk.WalkSignup;
import com.fu.pets.social.domain.walk.WalkSignupStatus;
import com.fu.pets.social.domain.walk.WalkStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/**
 * Domain invariants for the WalkInvitation aggregate: creation validation (required fields, scale
 * limit), the signup / confirm / withdraw / check-in transitions, the check-in window and the
 * timed expiry / no-show advance.
 */
class WalkDomainTest {

    private static final LocalDateTime BASE = LocalDateTime.of(2026, 12, 28, 15, 0);
    /** 创建时的「当前时间」，早于 BASE，使既有用例的活动时间仍在未来。 */
    private static final LocalDateTime NOW = BASE.minusDays(1);
    private static final long INITIATOR = 1L;
    private static final long DOG_A = 2L;
    private static final long DOG_B = 3L;

    // T1 / AC1 — creation validation
    @Test
    void createRequiresMandatoryFields() {
        assertError(SocialErrorCode.WALK_REQUIRED_MISSING,
                () -> WalkInvitation.create(INITIATOR, null, "北京", "朝阳区", "朝阳公园", null, 5, NOW));
        assertError(SocialErrorCode.WALK_REQUIRED_MISSING,
                () -> WalkInvitation.create(INITIATOR, BASE, null, "朝阳区", "朝阳公园", null, 5, NOW));
        assertError(SocialErrorCode.WALK_REQUIRED_MISSING,
                () -> WalkInvitation.create(INITIATOR, BASE, "北京", null, "朝阳公园", null, 5, NOW));
        assertError(SocialErrorCode.WALK_REQUIRED_MISSING,
                () -> WalkInvitation.create(INITIATOR, BASE, "北京", "朝阳区", null, null, 5, NOW));
        assertError(SocialErrorCode.BAD_REQUEST,
                () -> WalkInvitation.create(null, BASE, "北京", "朝阳区", "朝阳公园", null, 5, NOW));
    }

    // T1 / AC1 — scale limit
    @Test
    void createRejectsScaleOverLimitAndDefaultsWhenAbsent() {
        assertError(SocialErrorCode.WALK_SCALE_LIMIT,
                () -> WalkInvitation.create(INITIATOR, BASE, "北京", "朝阳区", "朝阳公园", null, 101, NOW));
        assertError(SocialErrorCode.BAD_REQUEST,
                () -> WalkInvitation.create(INITIATOR, BASE, "北京", "朝阳区", "朝阳公园", null, 0, NOW));

        WalkInvitation defaulted = WalkInvitation.create(INITIATOR, BASE, "北京", "朝阳区", "朝阳公园", null, null, NOW);
        assertThat(defaulted.getMaxPets()).isEqualTo(2);
        assertThat(defaulted.getStatus()).isEqualTo(WalkStatus.RECRUITING);

        WalkInvitation atLimit = WalkInvitation.create(INITIATOR, BASE, "北京", "朝阳区", "朝阳公园", null, 100, NOW);
        assertThat(atLimit.getMaxPets()).isEqualTo(100);
    }

    // T1 / AC1 — dateTime must be strictly in the future (> now)
    @Test
    void createRequiresFutureDateTime() {
        assertError(SocialErrorCode.WALK_TIME_NOT_FUTURE,
                () -> WalkInvitation.create(INITIATOR, BASE, "北京", "朝阳区", "朝阳公园", null, 5, BASE));
        assertError(SocialErrorCode.WALK_TIME_NOT_FUTURE,
                () -> WalkInvitation.create(INITIATOR, BASE, "北京", "朝阳区", "朝阳公园", null, 5, BASE.plusMinutes(1)));

        WalkInvitation future = WalkInvitation.create(INITIATOR, BASE.plusMinutes(1), "北京", "朝阳区", "朝阳公园", null, 5, BASE);
        assertThat(future.getStatus()).isEqualTo(WalkStatus.RECRUITING);
    }

    // T2 / AC2 — signup moves RECRUITING -> PENDING_CONFIRM and multiple signups are allowed
    @Test
    void signupMovesToPendingConfirmAndAllowsMultiple() {
        WalkInvitation walk = WalkInvitation.create(INITIATOR, BASE, "北京", "朝阳区", "朝阳公园", null, 5, NOW);

        WalkSignup first = walk.signup(DOG_A);
        assertThat(first.getStatus()).isEqualTo(WalkSignupStatus.SIGNED);
        assertThat(walk.getStatus()).isEqualTo(WalkStatus.PENDING_CONFIRM);

        walk.signup(DOG_B);
        assertThat(walk.getStatus()).isEqualTo(WalkStatus.PENDING_CONFIRM);
        assertThat(walk.activeSignupCount()).isEqualTo(2);
    }

    // T2 / AC2 — full signup rejected
    @Test
    void signupIsRejectedWhenFull() {
        WalkInvitation walk = WalkInvitation.create(INITIATOR, BASE, "北京", "朝阳区", "朝阳公园", null, 1, NOW);
        walk.signup(DOG_A);
        assertError(SocialErrorCode.WALK_FULL, () -> walk.signup(DOG_B));
    }

    // T2 / AC3 — confirm moves PENDING_CONFIRM -> SUCCESS and marks the signup CONFIRMED
    @Test
    void confirmMovesPendingConfirmToSuccess() {
        WalkInvitation walk = walkWithOneSignup();
        assertThat(walk.getStatus()).isEqualTo(WalkStatus.PENDING_CONFIRM);

        walk.confirmSignup(signupId(walk, DOG_A));

        assertThat(walk.getStatus()).isEqualTo(WalkStatus.SUCCESS);
        assertThat(walk.getSignups().get(0).getStatus()).isEqualTo(WalkSignupStatus.CONFIRMED);
    }

    // T2 — illegal state transitions
    @Test
    void illegalTransitionsAreRejected() {
        WalkInvitation recruiting = WalkInvitation.create(INITIATOR, BASE, "北京", "朝阳区", "朝阳公园", null, 5, NOW);
        assertError(SocialErrorCode.WALK_STATE_INVALID, () -> recruiting.confirmSignup(1L));
        assertError(SocialErrorCode.WALK_STATE_INVALID, () -> recruiting.checkin(INITIATOR, BASE));
        assertError(SocialErrorCode.WALK_STATE_INVALID, () -> recruiting.withdrawSignup(1L));

        WalkInvitation success = successWalk();
        assertError(SocialErrorCode.WALK_STATE_INVALID, () -> success.signup(DOG_B));
    }

    // T2 / AC4 — check-in window and participant rules
    @Test
    void checkinRespectsWindowAndParticipants() {
        WalkInvitation walk = successWalk();

        // non-participant -> 50007
        assertError(SocialErrorCode.WALK_NOT_PARTICIPANT, () -> walk.checkin(99L, BASE));

        // outside window -> 50004 (window is [14:00, 16:00])
        assertError(SocialErrorCode.WALK_CHECKIN_WINDOW, () -> walk.checkin(INITIATOR, BASE.minusHours(1).minusMinutes(1)));
        assertError(SocialErrorCode.WALK_CHECKIN_WINDOW, () -> walk.checkin(INITIATOR, BASE.plusHours(1).plusMinutes(1)));

        // inside window (inclusive edges) -> ok, and only FULFILLED once everyone checked in
        walk.checkin(INITIATOR, BASE);
        assertThat(walk.getStatus()).isEqualTo(WalkStatus.SUCCESS);

        walk.checkin(DOG_A, BASE);
        assertThat(walk.getStatus()).isEqualTo(WalkStatus.FULFILLED);
    }

    // T3 / AC5 — withdraw returns to RECRUITING
    @Test
    void withdrawReturnsToRecruiting() {
        // PENDING_CONFIRM with all signups withdrawn -> RECRUITING
        WalkInvitation pending = walkWithOneSignup();
        pending.withdrawSignup(signupId(pending, DOG_A));
        assertThat(pending.getStatus()).isEqualTo(WalkStatus.RECRUITING);
        assertThat(pending.activeSignupCount()).isZero();

        // SUCCESS with a confirmed signup withdrawn -> RECRUITING
        WalkInvitation success = successWalk();
        success.withdrawSignup(signupId(success, DOG_A));
        assertThat(success.getStatus()).isEqualTo(WalkStatus.RECRUITING);
    }

    // 已签到参与者不可撤回（50005），且状态机不被污染
    @Test
    void withdrawRejectsCheckedInParticipant() {
        WalkInvitation walk = successWalk();
        walk.checkin(DOG_A, BASE);

        assertThat(walk.isCheckedIn(DOG_A)).isTrue();
        assertError(SocialErrorCode.WALK_STATE_INVALID, () -> walk.withdrawSignup(signupId(walk, DOG_A)));

        assertThat(walk.getStatus()).isEqualTo(WalkStatus.SUCCESS);
        assertThat(walk.getSignups().get(0).getStatus()).isEqualTo(WalkSignupStatus.CONFIRMED);
    }

    // T3 / AC5 — cancel from open states, terminal states rejected
    @Test
    void cancelFromOpenStates() {
        WalkInvitation recruiting = WalkInvitation.create(INITIATOR, BASE, "北京", "朝阳区", "朝阳公园", null, 5, NOW);
        recruiting.cancel();
        assertThat(recruiting.getStatus()).isEqualTo(WalkStatus.CANCELLED);

        WalkInvitation pending = walkWithOneSignup();
        pending.cancel();
        assertThat(pending.getStatus()).isEqualTo(WalkStatus.CANCELLED);

        WalkInvitation success = successWalk();
        success.cancel();
        assertThat(success.getStatus()).isEqualTo(WalkStatus.CANCELLED);

        assertError(SocialErrorCode.WALK_STATE_INVALID, () -> success.cancel());
    }

    // T4 / AC7 — timed advance
    @Test
    void expireWhenTimeReachedWithoutGroup() {
        WalkInvitation recruiting = WalkInvitation.create(INITIATOR, BASE, "北京", "朝阳区", "朝阳公园", null, 5, NOW);
        assertThat(recruiting.expireIfTimedOut(BASE.minusMinutes(1))).isFalse();
        assertThat(recruiting.expireIfTimedOut(BASE)).isTrue();
        assertThat(recruiting.getStatus()).isEqualTo(WalkStatus.EXPIRED);
        assertThat(recruiting.expireIfTimedOut(BASE.plusDays(1))).isFalse();

        WalkInvitation pending = walkWithOneSignup();
        assertThat(pending.expireIfTimedOut(BASE)).isTrue();
        assertThat(pending.getStatus()).isEqualTo(WalkStatus.EXPIRED);
    }

    // T4 / AC7 — no-show when the window closes without everyone checking in
    @Test
    void noShowWhenWindowCloses() {
        WalkInvitation success = successWalk();

        // window still open (<= +1h) -> not no-show
        assertThat(success.markNoShowIfWindowClosed(BASE.plusHours(1))).isFalse();

        // window closed -> no-show
        assertThat(success.markNoShowIfWindowClosed(BASE.plusHours(1).plusMinutes(1))).isTrue();
        assertThat(success.getStatus()).isEqualTo(WalkStatus.NO_SHOW);

        // terminal state no longer changes
        assertThat(success.markNoShowIfWindowClosed(BASE.plusDays(1))).isFalse();
        assertThat(success.expireIfTimedOut(BASE.plusDays(1))).isFalse();
    }

    // S10 / 举报下架 — moderation sets OFFLINE (an 8th state outside the 7-state lifecycle)
    @Test
    void markOfflineSetsOfflineStatus() {
        WalkInvitation walk = WalkInvitation.create(INITIATOR, BASE, "北京", "朝阳区", "朝阳公园", null, 5, NOW);
        walk.markOffline();

        assertThat(walk.getStatus()).isEqualTo(WalkStatus.OFFLINE);
    }

    private WalkInvitation walkWithOneSignup() {
        WalkInvitation walk = WalkInvitation.create(INITIATOR, BASE, "北京", "朝阳区", "朝阳公园", null, 5, NOW);
        walk.signup(DOG_A);
        walk.getSignups().get(0).setId(10L);
        return walk;
    }

    private WalkInvitation successWalk() {
        WalkInvitation walk = walkWithOneSignup();
        walk.confirmSignup(signupId(walk, DOG_A));
        return walk;
    }

    private long signupId(WalkInvitation walk, Long petId) {
        return walk.getSignups().stream()
                .filter(s -> petId.equals(s.getPetId()))
                .findFirst()
                .orElseThrow()
                .getId();
    }

    private void assertError(SocialErrorCode expected, Runnable action) {
        SocialException ex = catchThrowableOfType(action::run, SocialException.class);
        assertThat(ex).as("throws SocialException").isNotNull();
        assertThat(ex.errorCode()).isEqualTo(expected);
    }
}
