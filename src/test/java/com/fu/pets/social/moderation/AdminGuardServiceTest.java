package com.fu.pets.social.moderation;

import com.fu.pets.social.identity.application.UserSearchResult;
import com.fu.pets.social.identity.application.port.out.UserRepository;
import com.fu.pets.social.identity.domain.Role;
import com.fu.pets.social.identity.domain.User;
import com.fu.pets.social.common.SocialErrorCode;
import com.fu.pets.social.common.SocialException;
import com.fu.pets.social.application.moderation.port.in.AdminGuard;
import com.fu.pets.social.application.moderation.service.AdminGuardService;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit coverage for the admin role guard: a caller bound to the {@code admin} role passes, any
 * other caller (or a missing caller) fails with {@code 70001}. Uses a hand-written {@link
 * UserRepository} stub to avoid framework coupling in the application layer.
 */
class AdminGuardServiceTest {

    private final StubUserRepository userRepository = new StubUserRepository();
    private final AdminGuard adminGuard = new AdminGuardService(userRepository);

    @Test
    void adminRolePasses() {
        userRepository.roleCodes = Set.of("admin");
        adminGuard.requireAdmin(1L);
    }

    @Test
    void nonAdminRoleThrows70001() {
        userRepository.roleCodes = Set.of("user");
        assertThatThrownBy(() -> adminGuard.requireAdmin(2L))
                .isInstanceOfSatisfying(SocialException.class, e ->
                        assertThat(e.errorCode()).isEqualTo(SocialErrorCode.ADMIN_ONLY));
    }

    @Test
    void missingRoleThrows70001() {
        userRepository.roleCodes = Set.of();
        assertThatThrownBy(() -> adminGuard.requireAdmin(3L))
                .isInstanceOfSatisfying(SocialException.class, e ->
                        assertThat(e.errorCode()).isEqualTo(SocialErrorCode.ADMIN_ONLY));
    }

    @Test
    void nullUserIdThrows70001() {
        assertThatThrownBy(() -> adminGuard.requireAdmin(null))
                .isInstanceOfSatisfying(SocialException.class, e ->
                        assertThat(e.errorCode()).isEqualTo(SocialErrorCode.ADMIN_ONLY));
    }

    private static final class StubUserRepository implements UserRepository {

        Set<String> roleCodes = Set.of();

        @Override
        public Set<String> findRoleCodesByUserId(Long userId) {
            return roleCodes;
        }

        @Override
        public User save(User user) {
            return user;
        }

        @Override
        public User update(User user) {
            return user;
        }

        @Override
        public Optional<User> findById(Long id) {
            return Optional.empty();
        }

        @Override
        public Optional<User> findByUsername(String username) {
            return Optional.empty();
        }

        @Override
        public Optional<User> findByEmail(String email) {
            return Optional.empty();
        }

        @Override
        public Optional<User> findByPhone(String phone) {
            return Optional.empty();
        }

        @Override
        public UserSearchResult search(String keyword, int page, int size) {
            return new UserSearchResult(List.of(), 0);
        }

        @Override
        public void replaceUserRoles(Long userId, Set<Long> roleIds) {
        }

        @Override
        public Map<Long, List<Role>> findRolesByUserIds(Set<Long> userIds) {
            return Map.of();
        }

        @Override
        public Set<Long> findRoleIdsByUserId(Long userId) {
            return Set.of();
        }

        @Override
        public Set<String> findPermissionCodesByUserId(Long userId) {
            return Set.of();
        }
    }
}
