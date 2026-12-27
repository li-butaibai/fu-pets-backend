package com.fu.pets.social.walk.domain;

import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;

import java.time.LocalDateTime;

/**
 * Child entity of {@link WalkInvitation}: a message under a walk. Stands in for 1:1 private chat;
 * any logged-in user can post and read.
 */
public class WalkMessage {

    private Long id;
    private Long invitationId;
    private Long petId;
    private String content;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public WalkMessage() {
    }

    public static WalkMessage create(Long invitationId, Long petId, String content) {
        if (content == null || content.isBlank()) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        WalkMessage message = new WalkMessage();
        message.invitationId = invitationId;
        message.petId = petId;
        message.content = content.trim();
        message.createdAt = LocalDateTime.now();
        message.updatedAt = message.createdAt;
        return message;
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

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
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
