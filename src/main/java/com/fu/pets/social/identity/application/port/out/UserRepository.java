package com.fu.pets.social.identity.application.port.out;

import com.fu.pets.social.identity.application.UserSearchResult;
import com.fu.pets.social.identity.domain.Role;
import com.fu.pets.social.identity.domain.User;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Outbound port for the user aggregate and its cross-aggregate permission aggregation.
 */
public interface UserRepository {

    User save(User user);

    /**
     * Persists the user-aggregate fields only; role bindings are left untouched. Used by the
     * user-management update flow (role bindings are replaced separately).
     */
    User update(User user);

    Optional<User> findById(Long id);

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    Optional<User> findByPhone(String phone);

    /**
     * Keyword paginated search over username / nickname / region names / role names / status.
     */
    UserSearchResult search(String keyword, int page, int size);

    void replaceUserRoles(Long userId, Set<Long> roleIds);

    Map<Long, List<Role>> findRolesByUserIds(Set<Long> userIds);

    Set<Long> findRoleIdsByUserId(Long userId);

    Set<String> findRoleCodesByUserId(Long userId);

    Set<String> findPermissionCodesByUserId(Long userId);
}
