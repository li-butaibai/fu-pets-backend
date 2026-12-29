package com.fu.pets.social.identity.application.service;

import com.fu.pets.social.identity.application.AuthenticatedUser;
import com.fu.pets.social.identity.application.port.in.AuthenticatedUserQuery;
import com.fu.pets.social.identity.application.port.out.UserRepository;
import com.fu.pets.social.identity.domain.User;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.Set;

/**
 * Assembles a user's current status and aggregated permission codes. Disabled / soft-deleted /
 * unknown users yield empty, so the caller treats them as unauthenticated.
 */
@Service
public class AuthenticatedUserQueryService implements AuthenticatedUserQuery {

    private final UserRepository userRepository;

    public AuthenticatedUserQueryService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public Optional<AuthenticatedUser> load(Long userId) {
        Optional<User> user = userRepository.findById(userId);
        if (user.isEmpty() || !user.get().isEnabled()) {
            return Optional.empty();
        }
        Set<String> permissions = userRepository.findPermissionCodesByUserId(userId);
        return Optional.of(new AuthenticatedUser(
                user.get().getId(),
                user.get().getUsername(),
                user.get().getStatus(),
                permissions
        ));
    }
}
