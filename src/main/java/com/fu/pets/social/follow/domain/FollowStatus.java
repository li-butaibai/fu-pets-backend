package com.fu.pets.social.follow.domain;

/**
 * Lifecycle state of a follow relationship: PENDING awaits the target owner's decision, FOLLOWING
 * is the active relationship and REJECTED is the terminal "not approved" state that may be
 * re-applied by the follower.
 */
public enum FollowStatus {
    PENDING,
    FOLLOWING,
    REJECTED
}
