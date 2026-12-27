package com.fu.pets.social.walk.domain;

import java.time.LocalDateTime;

/**
 * Child entity of {@link WalkInvitation}: a check-in record for one pet (the initiator or a
 * confirmed participant). One row per pet per walk (unique constraint), so the walk is FULFILLED
 * when the initiator and every confirmed signup have a check-in.
 */
public class WalkCheckin {

    private Long id;
    private Long invitationId;
    private Long petId;
    private LocalDateTime checkedInAt;

    public WalkCheckin() {
    }

    public static WalkCheckin create(Long invitationId, Long petId, LocalDateTime checkedInAt) {
        WalkCheckin checkin = new WalkCheckin();
        checkin.invitationId = invitationId;
        checkin.petId = petId;
        checkin.checkedInAt = checkedInAt;
        return checkin;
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

    public LocalDateTime getCheckedInAt() {
        return checkedInAt;
    }

    public void setCheckedInAt(LocalDateTime checkedInAt) {
        this.checkedInAt = checkedInAt;
    }
}
