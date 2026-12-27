package com.fu.pets.social.notification.application.port.in;

import com.fu.pets.social.common.NotificationType;

/**
 * Decoupled write port produced by this story. Producing subdomains (follow / post / walk) call
 * {@link #write} when an event fires, without touching the notification persistence internals.
 */
public interface NotificationWriter {

    /**
     * Records an unread notification for {@code recipientId}. {@code refType}/{@code refId} point at
     * the related object and are optional as a pair (both present or both absent).
     */
    void write(Long recipientId, NotificationType type, String refType, Long refId);
}
