package com.fu.pets.identity.application.port.in;

import com.fu.pets.identity.application.CreateRoleCommand;
import com.fu.pets.identity.application.UpdateRoleCommand;
import com.fu.pets.identity.domain.Role;

/**
 * Inbound port for role management: create, update and delete. Listing stays on the read-side
 * {@link RoleQuery}. Every operation is gated by the {@code role:manage} authority at the web
 * boundary.
 */
public interface RoleManageUseCase {

    Role createRole(CreateRoleCommand command);

    Role updateRole(Long id, UpdateRoleCommand command);

    void deleteRole(Long id);
}
