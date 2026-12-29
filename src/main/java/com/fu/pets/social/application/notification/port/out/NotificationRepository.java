package com.fu.pets.social.application.notification.port.out;

import com.fu.pets.social.domain.notification.Notification;

import java.util.List;
import java.util.Optional;

/**
 * Outbound port for the notification aggregate.
 */
public interface NotificationRepository {

    Notification save(Notification notification);

    Notification update(Notification notification);

    Optional<Notification> findById(Long id);

    List<Notification> findByRecipientIdOrderByCreatedAtDesc(Long recipientId);
}
