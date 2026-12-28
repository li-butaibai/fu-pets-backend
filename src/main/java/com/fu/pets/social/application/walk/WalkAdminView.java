package com.fu.pets.social.application.walk;

import java.time.LocalDateTime;

/**
 * Admin-facing read model for a walk invitation: the invitation facts plus the initiator's owner
 * account id (resolved through the pet subdomain's read port).
 */
public record WalkAdminView(
        Long id,
        Long initiatorPetId,
        Long initiatorOwnerId,
        LocalDateTime dateTime,
        String city,
        String district,
        String location,
        String note,
        Integer maxPets,
        String status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt) {
}
