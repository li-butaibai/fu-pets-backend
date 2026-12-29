package com.fu.pets.social.identity.application.port.out;

import com.fu.pets.social.identity.domain.Role;

import java.util.List;
import java.util.Optional;

/**
 * Outbound port for roles. {@code findAll} returns roles with their permission ids populated;
 * the single-role lookups are existence/identity queries used by user management.
 */
public interface RoleRepository {

    Optional<Role> findById(Long id);

    Optional<Role> findByCode(String code);

    List<Role> findAll();

    Role save(Role role);

    void deleteById(Long id);

    /**
     * Whether any row in {@code user_role} still references the given role id.
     */
    boolean existsUserRoleReference(Long roleId);
}
