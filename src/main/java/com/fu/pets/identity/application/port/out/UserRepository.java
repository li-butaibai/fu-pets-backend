package com.fu.pets.identity.application.port.out;

import com.fu.pets.identity.domain.User;

import java.util.Optional;
import java.util.Set;

/**
 * Outbound port for the user aggregate and its cross-aggregate permission aggregation.
 */
public interface UserRepository {

    User save(User user);

    Optional<User> findById(Long id);

    Optional<User> findByUsername(String username);

    Set<Long> findRoleIdsByUserId(Long userId);

    Set<String> findRoleCodesByUserId(Long userId);

    Set<String> findPermissionCodesByUserId(Long userId);
}
