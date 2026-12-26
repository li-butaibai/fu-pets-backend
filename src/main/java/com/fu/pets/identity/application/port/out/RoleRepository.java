package com.fu.pets.identity.application.port.out;

import com.fu.pets.identity.domain.Role;

import java.util.List;
import java.util.Optional;

/**
 * Outbound port for roles.
 */
public interface RoleRepository {

    Optional<Role> findById(Long id);

    Optional<Role> findByCode(String code);

    List<Role> findAll();
}
