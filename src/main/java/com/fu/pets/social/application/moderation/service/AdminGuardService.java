package com.fu.pets.social.application.moderation.service;

import com.fu.pets.social.identity.application.port.out.UserRepository;
import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import com.fu.pets.social.application.moderation.port.in.AdminGuard;
import org.springframework.stereotype.Service;

/**
 * Admin role guard: a caller is an admin when its identity roles include {@code admin} (the preset
 * role seeded by the identity context), otherwise {@code 70001}.
 */
@Service
public class AdminGuardService implements AdminGuard {

    private static final String ADMIN_ROLE_CODE = "admin";

    private final UserRepository userRepository;

    public AdminGuardService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public void requireAdmin(Long userId) {
        if (userId == null || !userRepository.findRoleCodesByUserId(userId).contains(ADMIN_ROLE_CODE)) {
            throw new SocialException(SocialErrorCode.ADMIN_ONLY);
        }
    }
}
