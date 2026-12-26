package com.fu.pets.identity.adapter.in.web;

import com.fu.pets.identity.domain.Role;

/**
 * Role catalog entry for the read-only {@code GET /api/roles} endpoint.
 */
public record RoleResponse(Long id, String code, String name, boolean system) {

    public static RoleResponse from(Role role) {
        return new RoleResponse(role.getId(), role.getCode(), role.getName(), role.isSystem());
    }
}
