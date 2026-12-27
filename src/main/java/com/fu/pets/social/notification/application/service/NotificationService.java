package com.fu.pets.social.notification.application.service;

import com.fu.pets.social.common.NotificationType;
import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import com.fu.pets.social.notification.application.NotificationView;
import com.fu.pets.social.notification.application.port.in.NotificationUseCase;
import com.fu.pets.social.notification.application.port.in.NotificationWriter;
import com.fu.pets.social.notification.application.port.out.NotificationRepository;
import com.fu.pets.social.notification.domain.Notification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Notification flows: the decoupled {@link NotificationWriter} records an unread notification when a
 * social or walk event fires (same transaction as the caller), while {@link NotificationUseCase}
 * lists the current account's notifications time-descending and marks one as read.
 */
@Service
public class NotificationService implements NotificationUseCase, NotificationWriter {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    @Transactional
    public void write(Long recipientId, NotificationType type, String refType, Long refId) {
        notificationRepository.save(Notification.create(recipientId, type, refType, refId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificationView> listNotifications(Long recipientId) {
        return notificationRepository.findByRecipientIdOrderByCreatedAtDesc(recipientId).stream()
                .map(this::toView)
                .toList();
    }

    @Override
    @Transactional
    public NotificationView markRead(Long recipientId, Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new SocialException(SocialErrorCode.RESOURCE_NOT_FOUND));
        if (!notification.isOwnedBy(recipientId)) {
            throw new SocialException(SocialErrorCode.FORBIDDEN);
        }
        notification.markRead();
        return toView(notificationRepository.update(notification));
    }

    private NotificationView toView(Notification notification) {
        return new NotificationView(
                notification.getId(),
                notification.getType().name(),
                notification.getRefType(),
                notification.getRefId(),
                notification.isRead(),
                notification.getCreatedAt());
    }
}
