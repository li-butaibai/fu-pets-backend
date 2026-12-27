package com.fu.pets.social.notification.adapter.out.persistence;

import com.fu.pets.social.notification.application.port.out.NotificationRepository;
import com.fu.pets.social.notification.domain.Notification;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Outbound adapter: adapts the notification aggregate port to Spring Data JPA. The list query orders
 * by {@code created_at DESC, id DESC} so equal-timestamp rows still return deterministically.
 */
@Component
public class NotificationPersistenceAdapter implements NotificationRepository {

    private final NotificationJpaRepository notificationJpaRepository;

    public NotificationPersistenceAdapter(NotificationJpaRepository notificationJpaRepository) {
        this.notificationJpaRepository = notificationJpaRepository;
    }

    @Override
    public Notification save(Notification notification) {
        NotificationJpaEntity saved = notificationJpaRepository.save(toEntity(notification));
        notification.setId(saved.getId());
        return notification;
    }

    @Override
    public Notification update(Notification notification) {
        return toDomain(notificationJpaRepository.save(toEntity(notification)));
    }

    @Override
    public Optional<Notification> findById(Long id) {
        return notificationJpaRepository.findById(id).map(this::toDomain);
    }

    @Override
    public List<Notification> findByRecipientIdOrderByCreatedAtDesc(Long recipientId) {
        return notificationJpaRepository.findByRecipientIdOrderByCreatedAtDescIdDesc(recipientId).stream()
                .map(this::toDomain)
                .toList();
    }

    private Notification toDomain(NotificationJpaEntity entity) {
        Notification notification = new Notification();
        notification.setId(entity.getId());
        notification.setRecipientId(entity.getRecipientId());
        notification.setType(entity.getType());
        notification.setRefType(entity.getRefType());
        notification.setRefId(entity.getRefId());
        notification.setRead(entity.isRead());
        notification.setCreatedAt(entity.getCreatedAt());
        notification.setUpdatedAt(entity.getUpdatedAt());
        return notification;
    }

    private NotificationJpaEntity toEntity(Notification notification) {
        NotificationJpaEntity entity = new NotificationJpaEntity();
        entity.setId(notification.getId());
        entity.setRecipientId(notification.getRecipientId());
        entity.setType(notification.getType());
        entity.setRefType(notification.getRefType());
        entity.setRefId(notification.getRefId());
        entity.setRead(notification.isRead());
        entity.setCreatedAt(notification.getCreatedAt());
        entity.setUpdatedAt(notification.getUpdatedAt());
        return entity;
    }
}
