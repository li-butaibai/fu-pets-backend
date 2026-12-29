package com.fu.pets.social.identity.application.service;

import com.fu.pets.social.identity.application.UserProfile;
import com.fu.pets.social.identity.application.port.in.UserProfileQuery;
import com.fu.pets.social.identity.application.port.out.UserRepository;
import com.fu.pets.social.identity.domain.User;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.Set;

/**
 * Assembles the current user's profile: identity fields plus the role codes and permission codes
 * aggregated through its roles. Disabled / soft-deleted / unknown users yield empty.
 */
@Service
public class UserProfileQueryService implements UserProfileQuery {

    private final UserRepository userRepository;

    public UserProfileQueryService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public Optional<UserProfile> loadProfile(Long userId) {
        Optional<User> user = userRepository.findById(userId);
        if (user.isEmpty() || !user.get().isEnabled()) {
            return Optional.empty();
        }
        User u = user.get();
        Set<String> roles = userRepository.findRoleCodesByUserId(userId);
        Set<String> permissions = userRepository.findPermissionCodesByUserId(userId);
        return Optional.of(new UserProfile(
                u.getId(),
                u.getUsername(),
                u.getNickname(),
                u.getAvatar(),
                roles,
                permissions
        ));
    }
}
