package com.fu.pets.social.walk.domain;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;

import java.time.LocalDateTime;

/**
 * Child entity of {@link WalkInvitation}: one pet's application to join a walk. SIGNED and CONFIRMED
 * are "active" (counted toward capacity); WITHDRAWN is inactive and may be reactivated by signing up
 * again.
 */
public class WalkSignup {

    private Long id;
    private Long invitationId;
    private Long petId;
    private WalkSignupStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public WalkSignup() {
    }

    public static WalkSignup create(Long invitationId, Long petId) {
        WalkSignup signup = new WalkSignup();
        signup.invitationId = invitationId;
        signup.petId = petId;
        signup.status = WalkSignupStatus.SIGNED;
        signup.createdAt = LocalDateTime.now();
        signup.updatedAt = signup.createdAt;
        return signup;
    }

    public void confirm() {
        requireActive();
        this.status = WalkSignupStatus.CONFIRMED;
        this.updatedAt = LocalDateTime.now();
    }

    public void withdraw() {
        requireActive();
        this.status = WalkSignupStatus.WITHDRAWN;
        this.updatedAt = LocalDateTime.now();
    }

    public void reactivate() {
        if (this.status != WalkSignupStatus.WITHDRAWN) {
            throw new SocialException(SocialErrorCode.WALK_STATE_INVALID);
        }
        this.status = WalkSignupStatus.SIGNED;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isActive() {
        return status == WalkSignupStatus.SIGNED || status == WalkSignupStatus.CONFIRMED;
    }

    public boolean isConfirmed() {
        return status == WalkSignupStatus.CONFIRMED;
    }

    private void requireActive() {
        if (!isActive()) {
            throw new SocialException(SocialErrorCode.WALK_STATE_INVALID);
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getInvitationId() {
        return invitationId;
    }

    public void setInvitationId(Long invitationId) {
        this.invitationId = invitationId;
    }

    public Long getPetId() {
        return petId;
    }

    public void setPetId(Long petId) {
        this.petId = petId;
    }

    public WalkSignupStatus getStatus() {
        return status;
    }

    public void setStatus(WalkSignupStatus status) {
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
