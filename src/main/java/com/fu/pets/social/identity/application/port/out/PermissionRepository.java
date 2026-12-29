package com.fu.pets.social.identity.application.port.out;

import com.fu.pets.social.identity.domain.Permission;

import java.util.List;
import java.util.Optional;

/**
 * Outbound port for the permission dictionary.
 */
public interface PermissionRepository {

    List<Permission> findAll();

    Optional<Permission> findById(Long id);

    Optional<Permission> findByCode(String code);

    Permission save(Permission permission);

    void deleteById(Long id);

    /**
     * Whether any row in {@code role_permission} still references the given permission id.
     */
    boolean existsRolePermissionReference(Long permissionId);
}
