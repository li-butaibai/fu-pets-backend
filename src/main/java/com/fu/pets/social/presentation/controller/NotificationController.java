package com.fu.pets.social.presentation.controller;

import com.fu.pets.social.application.notification.port.in.NotificationUseCase;
import com.fu.pets.social.presentation.dto.response.NotificationResponse;
import com.fu.pets.social.presentation.mapper.NotificationMapper;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST adapter for the notification reading flows. Both endpoints require a valid access token; the
 * recipient is always the current account.
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationUseCase notificationUseCase;

    public NotificationController(NotificationUseCase notificationUseCase) {
        this.notificationUseCase = notificationUseCase;
    }

    @GetMapping
    public List<NotificationResponse> list() {
        return notificationUseCase.listNotifications(currentUserId()).stream()
                .map(NotificationMapper::toResponse)
                .toList();
    }

    @PostMapping("/{id}/read")
    public NotificationResponse markRead(@PathVariable Long id) {
        return NotificationMapper.toResponse(notificationUseCase.markRead(currentUserId(), id));
    }

    private Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return (Long) authentication.getDetails();
    }
}
