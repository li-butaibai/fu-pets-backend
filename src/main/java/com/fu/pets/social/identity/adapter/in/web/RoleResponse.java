package com.fu.pets.social.identity.adapter.in.web;

import com.fu.pets.social.identity.domain.Role;

import java.util.Set;

/**
 * Role catalog entry for {@code /api/roles}: id / code / name / system flag plus the set of
 * permission ids bound to the role (the checkbox source for the role form).
 */
public record RoleResponse(Long id, String code, String name, boolean system, Set<Long> permissionIds) {

    public static RoleResponse from(Role role) {
        return new RoleResponse(
                role.getId(),
                role.getCode(),
                role.getName(),
                role.isSystem(),
                role.getPermissionIds() == null ? Set.of() : role.getPermissionIds());
    }
}
