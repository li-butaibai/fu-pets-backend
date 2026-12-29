package com.fu.pets.social.identity.adapter.in.web;

import com.fu.pets.social.identity.domain.Permission;

/**
 * Permission-point dictionary entry (id / code / name).
 */
public record PermissionResponse(Long id, String code, String name) {

    public static PermissionResponse from(Permission permission) {
        return new PermissionResponse(permission.getId(), permission.getCode(), permission.getName());
    }
}
