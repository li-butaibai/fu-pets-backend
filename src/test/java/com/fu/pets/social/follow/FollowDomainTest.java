package com.fu.pets.social.follow;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import com.fu.pets.social.follow.domain.Follow;
import com.fu.pets.social.follow.domain.FollowStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/**
 * Domain invariants for the Follow aggregate: the direct FOLLOWING vs approval-gated PENDING
 * creation, the approve / reject transitions, the rejected re-apply path and the failure branches
 * (self-follow, null ids, illegal state transitions) mapped to stable social error codes.
 */
class FollowDomainTest {

    private static final long FOLLOWER = 1L;
    private static final long FOLLOWING = 2L;

    // F1 / AC1
    @Test
    void createWithoutApprovalIsFollowing() {
        Follow follow = Follow.create(FOLLOWER, FOLLOWING, false);

        assertThat(follow.getStatus()).isEqualTo(FollowStatus.FOLLOWING);
        assertThat(follow.getFollowerPetId()).isEqualTo(FOLLOWER);
        assertThat(follow.getFollowingPetId()).isEqualTo(FOLLOWING);
        assertThat(follow.isFollowing()).isTrue();
    }

    // F2 / AC2
    @Test
    void createWithApprovalIsPending() {
        Follow follow = Follow.create(FOLLOWER, FOLLOWING, true);

        assertThat(follow.getStatus()).isEqualTo(FollowStatus.PENDING);
        assertThat(follow.isPending()).isTrue();
    }

    // F2 / AC2
    @Test
    void approveMovesPendingToFollowing() {
        Follow follow = Follow.create(FOLLOWER, FOLLOWING, true);

        follow.approve();

        assertThat(follow.getStatus()).isEqualTo(FollowStatus.FOLLOWING);
    }

    // F2 / AC2
    @Test
    void rejectMovesPendingToRejected() {
        Follow follow = Follow.create(FOLLOWER, FOLLOWING, true);

        follow.reject();

        assertThat(follow.getStatus()).isEqualTo(FollowStatus.REJECTED);
        assertThat(follow.isRejected()).isTrue();
    }

    // F4 / AC2 — rejected requests can be re-applied, with or without approval
    @Test
    void reapplyFromRejectedMovesToPendingOrFollowing() {
        Follow follow = Follow.create(FOLLOWER, FOLLOWING, true);
        follow.reject();

        follow.reapply(true);
        assertThat(follow.getStatus()).isEqualTo(FollowStatus.PENDING);

        follow.reject();
        follow.reapply(false);
        assertThat(follow.getStatus()).isEqualTo(FollowStatus.FOLLOWING);
    }

    // F3 — invariants
    @Test
    void createRejectsSelfFollowAndNullIds() {
        assertError(SocialErrorCode.BAD_REQUEST, () -> Follow.create(FOLLOWER, FOLLOWER, false));
        assertError(SocialErrorCode.BAD_REQUEST, () -> Follow.create(null, FOLLOWING, false));
        assertError(SocialErrorCode.BAD_REQUEST, () -> Follow.create(FOLLOWER, null, false));
    }

    // F4 — illegal state transitions
    @Test
    void approveOrRejectNonPendingIsRejected() {
        Follow following = Follow.create(FOLLOWER, FOLLOWING, false);
        assertError(SocialErrorCode.BAD_REQUEST, following::approve);
        assertError(SocialErrorCode.BAD_REQUEST, following::reject);

        Follow rejected = Follow.create(FOLLOWER, FOLLOWING, true);
        rejected.reject();
        assertError(SocialErrorCode.BAD_REQUEST, rejected::approve);
        assertError(SocialErrorCode.BAD_REQUEST, rejected::reject);
    }

    // F4
    @Test
    void reapplyNonRejectedIsRejected() {
        Follow pending = Follow.create(FOLLOWER, FOLLOWING, true);
        assertError(SocialErrorCode.BAD_REQUEST, () -> pending.reapply(false));

        Follow following = Follow.create(FOLLOWER, FOLLOWING, false);
        assertError(SocialErrorCode.BAD_REQUEST, () -> following.reapply(true));
    }

    private void assertError(SocialErrorCode expected, Runnable action) {
        SocialException ex = catchThrowableOfType(action::run, SocialException.class);
        assertThat(ex).as("throws SocialException").isNotNull();
        assertThat(ex.errorCode()).isEqualTo(expected);
    }
}
