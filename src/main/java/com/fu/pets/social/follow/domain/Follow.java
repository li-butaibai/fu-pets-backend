package com.fu.pets.social.follow.domain;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;

import java.time.LocalDateTime;

/**
 * Follow aggregate root. A unidirectional pet-to-pet relationship; when the target pet requires
 * approval the relationship starts PENDING and the target owner may approve (FOLLOWING) or reject
 * (REJECTED). Rejected requests can be re-applied.
 */
public class Follow {

    private Long id;
    private Long followerPetId;
    private Long followingPetId;
    private FollowStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Follow() {
    }

    public static Follow create(Long followerPetId, Long followingPetId, boolean requiresApproval) {
        validate(followerPetId, followingPetId);
        Follow follow = new Follow();
        follow.followerPetId = followerPetId;
        follow.followingPetId = followingPetId;
        follow.status = requiresApproval ? FollowStatus.PENDING : FollowStatus.FOLLOWING;
        follow.createdAt = LocalDateTime.now();
        follow.updatedAt = follow.createdAt;
        return follow;
    }

    public void approve() {
        requirePending();
        this.status = FollowStatus.FOLLOWING;
        this.updatedAt = LocalDateTime.now();
    }

    public void reject() {
        requirePending();
        this.status = FollowStatus.REJECTED;
        this.updatedAt = LocalDateTime.now();
    }

    public void reapply(boolean requiresApproval) {
        if (this.status != FollowStatus.REJECTED) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        this.status = requiresApproval ? FollowStatus.PENDING : FollowStatus.FOLLOWING;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isPending() {
        return status == FollowStatus.PENDING;
    }

    public boolean isFollowing() {
        return status == FollowStatus.FOLLOWING;
    }

    public boolean isRejected() {
        return status == FollowStatus.REJECTED;
    }

    private static void validate(Long followerPetId, Long followingPetId) {
        if (followerPetId == null || followingPetId == null) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        if (followerPetId.equals(followingPetId)) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
    }

    private void requirePending() {
        if (this.status != FollowStatus.PENDING) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getFollowerPetId() {
        return followerPetId;
    }

    public void setFollowerPetId(Long followerPetId) {
        this.followerPetId = followerPetId;
    }

    public Long getFollowingPetId() {
        return followingPetId;
    }

    public void setFollowingPetId(Long followingPetId) {
        this.followingPetId = followingPetId;
    }

    public FollowStatus getStatus() {
        return status;
    }

    public void setStatus(FollowStatus status) {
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
