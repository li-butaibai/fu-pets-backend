package com.fu.pets.social.domain.notification;

import com.fu.pets.social.common.NotificationType;
import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;

import java.time.LocalDateTime;

/**
 * Notification aggregate root. A notification is a read/read transition on a single recipient (an
 * account) triggered by a social or walk event; the optional {@code refType}/{@code refId} pair
 * points at the related object (pet / post / walk invitation, extensible to future resources).
 */
public class Notification {

    private Long id;
    private Long recipientId;
    private NotificationType type;
    private String refType;
    private Long refId;
    private boolean read;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Notification() {
    }

    public static Notification create(Long recipientId, NotificationType type, String refType, Long refId) {
        if (recipientId == null) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        if (type == null) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        String normalizedRefType = normalizeRefType(refType);
        if ((refId == null) != (normalizedRefType == null)) {
            throw new SocialException(SocialErrorCode.BAD_REQUEST);
        }
        Notification notification = new Notification();
        notification.recipientId = recipientId;
        notification.type = type;
        notification.refType = normalizedRefType;
        notification.refId = refId;
        notification.read = false;
        notification.createdAt = LocalDateTime.now();
        notification.updatedAt = notification.createdAt;
        return notification;
    }

    public void markRead() {
        this.read = true;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isRead() {
        return read;
    }

    public boolean isOwnedBy(Long recipientId) {
        return this.recipientId != null && this.recipientId.equals(recipientId);
    }

    private static String normalizeRefType(String refType) {
        if (refType == null || refType.isBlank()) {
            return null;
        }
        return refType.trim();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getRecipientId() {
        return recipientId;
    }

    public void setRecipientId(Long recipientId) {
        this.recipientId = recipientId;
    }

    public NotificationType getType() {
        return type;
    }

    public void setType(NotificationType type) {
        this.type = type;
    }

    public String getRefType() {
        return refType;
    }

    public void setRefType(String refType) {
        this.refType = refType;
    }

    public Long getRefId() {
        return refId;
    }

    public void setRefId(Long refId) {
        this.refId = refId;
    }

    public void setRead(boolean read) {
        this.read = read;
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
