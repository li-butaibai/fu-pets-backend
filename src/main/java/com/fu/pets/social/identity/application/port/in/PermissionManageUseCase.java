package com.fu.pets.social.identity.application.port.in;

import com.fu.pets.social.identity.application.CreatePermissionCommand;
import com.fu.pets.social.identity.application.UpdatePermissionCommand;
import com.fu.pets.social.identity.domain.Permission;

import java.util.List;

/**
 * Inbound port for the permission-point dictionary: list, create, rename and delete. Every operation
 * is gated by the {@code permission:manage} authority at the web boundary.
 */
public interface PermissionManageUseCase {

    List<Permission> listPermissions();

    Permission createPermission(CreatePermissionCommand command);

    Permission updatePermission(Long id, UpdatePermissionCommand command);

    void deletePermission(Long id);
}
